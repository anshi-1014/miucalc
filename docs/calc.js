/* Miucalc 网页版的计算核心、算式编辑和排版。照 App 的 Engine.kt、Tree.kt、MathLayout.kt 写，用同一套测试题核对。Apache-2.0 */
(function (g) {
'use strict';
const ERR = { SYNTAX: ['算式还没写完整', "The expression isn't finished"], DIV0: ['不能除以 0', "Can't divide by 0"], DOT: ['小数点写错了', 'Check the decimal point'], PAREN: ['右括号多了一个', "There's an extra closing bracket"], NOREAL: ['这个算式没有实数结果', 'This has no real result'], BIG: ['结果太大了', 'The result is too large'], SQRT_NEG: ['负数不能开平方', "Can't take the square root of a negative number"], ROOT_NEG: ['负数不能开偶次方', "Can't take an even root of a negative number"], ROOT0: ['不能开 0 次方', "The root index can't be 0"], POW00: ['0 的 0 次方没有定义', '0 to the power of 0 is undefined'], LOG: ['对数里的数要大于 0', 'Logarithms need a number above 0'], LOGBASE: ['对数的底数要大于 0 且不等于 1', 'The log base must be above 0 and not 1'], FACT: ['阶乘只能用在 0 或正整数', 'Factorials need 0 or a positive whole number'], TAN: ['tan 在这个角度没有定义', 'tan is undefined at this angle'], ATRIG: ['反三角函数的数要在 -1 到 1 之间', 'Inverse sin and cos need a number from -1 to 1'], NCR: ['nCr 和 nPr 要用正整数，而且 n 不小于 r', 'nCr and nPr need whole numbers with n at least r'] };
class CalcError extends Error { constructor(k) { super(k); this.k = k; } }
const fail = k => { throw new CalcError(k); };

/* ---------- 树 ---------- */
const SLOTS = { CH: 0, VAR: 0, FN: 0, FRAC: 2, MIXED: 3, POW: 1, SQRT: 1, ROOT: 2, ABS: 1, LOGB: 2, SCI: 1 };
let ids = 0;
class Row { constructor(up = null, k = 0, id = ++ids) { this.up = up; this.k = k; this.id = id; this.c = []; } put(i, n) { n.at = this; this.c.splice(i, 0, n); } }
class Node {
  constructor(t, v = '', from = [], id = ++ids) { this.t = t; this.v = v; this.id = id; this.at = null; this.s = Array.from({ length: SLOTS[t] }, (_, k) => { const r = new Row(this, k); (from[k] || []).forEach(n => r.put(r.c.length, n.copy())); return r; }); }
  copy() { return new Node(this.t, this.v, this.s.map(r => r.c)); }
  is(set) { return this.t === 'CH' && this.v.length === 1 && set.includes(this.v); }
}
const ch = v => new Node('CH', v), chars = s => [...s].map(ch), rowOf = c => { const r = new Row(); c.forEach(n => r.put(r.c.length, n.copy())); return r; };
function toText(c) {
  const w = r => { const s = toText(r.c); return [...s].every(x => /\d/.test(x) || '.,πe'.includes(x)) ? s : `(${s})`; };
  return c.map(n => ({ CH: () => n.v, VAR: () => n.v, FN: () => (n.v[0] === 'a' ? n.v.slice(1) + '⁻¹(' : n.v + '('), FRAC: () => w(n.s[0]) + '/' + w(n.s[1]), MIXED: () => w(n.s[0]) + ' ' + w(n.s[1]) + '/' + w(n.s[2]), POW: () => '^' + w(n.s[0]), SCI: () => '×10^' + w(n.s[0]), SQRT: () => '√' + w(n.s[0]), ROOT: () => w(n.s[0]) + '√' + w(n.s[1]), ABS: () => '|' + toText(n.s[0].c) + '|', LOGB: () => 'log_' + w(n.s[0]) + '(' + toText(n.s[1].c) + ')' })[n.t]()).join('');
}

/* ---------- 精确数 ---------- */
const abs = n => n < 0n ? -n : n, bitsOf = n => { n = abs(n); return n === 0n ? 0 : n.toString(2).length; };
const gcd = (a, b) => { a = abs(a); b = abs(b); while (b) [a, b] = [b, a % b]; return a; };
class Q {
  constructor(n, d) { this.n = n; this.d = d; }
  add(o) { return Q.of(this.n * o.d + o.n * this.d, this.d * o.d); } mul(o) { return Q.of(this.n * o.n, this.d * o.d); } neg() { return new Q(-this.n, this.d); }
  get bits() { return Math.max(bitsOf(this.n), bitsOf(this.d)); }
  num() { if (this.bits < 1000) return Number(this.n) / Number(this.d); const sh = bitsOf(this.n) - bitsOf(this.d) - 64; const x = sh >= 0 ? this.n / (this.d << BigInt(sh)) : (this.n << BigInt(-sh)) / this.d; return Number(x) * 2 ** sh; }
  static of(n, d = 1n) { n = BigInt(n); d = BigInt(d); if (d === 0n) fail('DIV0'); let k = gcd(n, d); if (d < 0n) k = -k; return new Q(n / k, d / k); }
}
const LIMIT = 6000, term = (q, r = 1n, k = 0) => ({ q, r, k });
function norm(ts) { const m = new Map(); for (const t of ts) { const key = t.r + '|' + t.k, o = m.get(key); m.set(key, o ? term(o.q.add(t.q), t.r, t.k) : t); } const out = [...m.values()].filter(t => t.q.n !== 0n); return out.length > 6 || out.some(t => t.q.bits > LIMIT) ? null : out; }
class V {
  constructor(ex, f) { if (Number.isNaN(f)) fail('NOREAL'); if (!Number.isFinite(f)) fail('BIG'); this.ex = ex; this.f = f; }
  get isQ() { const x = this.ex; return !!x && (!x.length || (x.length === 1 && x[0].r === 1n && x[0].k === 0)); }
  get q() { return this.ex.length ? this.ex[0].q : Q.of(0); }
  get isInt() { return this.isQ && this.q.d === 1n; }
  static exact(t) { return new V(t, t.reduce((s, x) => s + x.q.num() * Math.sqrt(Number(x.r)) * Math.PI ** x.k, 0)); }
  static num(f) { return new V(null, f); }
  static of(q) { if (!(q instanceof Q)) q = Q.of(q); return V.exact(q.n === 0n ? [] : [term(q)]); }
}
const PI = V.exact([term(Q.of(1), 1n, 1)]), one = a => a.ex && a.ex.length === 1 ? a.ex[0] : null;
function add(a, c) { if (a.ex && c.ex) { const n = norm([...a.ex, ...c.ex]); if (n) return V.exact(n); } let f = a.f + c.f; if (Math.abs(f) < 1e-14 * Math.max(Math.abs(a.f), Math.abs(c.f))) f = 0; return V.num(f); }
const neg = a => a.ex ? V.exact(a.ex.map(t => term(t.q.neg(), t.r, t.k))) : V.num(-a.f), sub = (a, c) => add(a, neg(c));
function mul(a, c) { if (a.ex && c.ex) { const n = norm(a.ex.flatMap(x => c.ex.map(y => { const k = gcd(x.r, y.r); return term(x.q.mul(y.q).mul(Q.of(k)), (x.r / k) * (y.r / k), x.k + y.k); }))); if (n) return V.exact(n); } return V.num(a.f * c.f); }
function inv(a) {
  const x = a.ex;
  if (x) {
    if (!x.length) fail('DIV0'); if (x.length === 1) { const t = x[0]; return V.exact([term(Q.of(t.q.d, t.q.n * t.r), t.r, -t.k)]); }
    if (x.length === 2 && x[0].k === x[1].k) { const c = V.exact([x[0], term(x[1].q.neg(), x[1].r, x[1].k)]), d = mul(a, c); if (one(d)) return mul(c, inv(d)); }
  }
  if (a.f === 0) fail('DIV0'); return V.num(1 / a.f);
}
const div = (a, c) => mul(a, inv(c));
function iroot(n, k) { if (n < 2n) return n; const kb = BigInt(k); let x = 1n << BigInt(Math.ceil(bitsOf(n) / k)); for (;;) { const y = ((kb - 1n) * x + n / x ** (kb - 1n)) / kb; if (y >= x) return x; x = y; } }
function sqrtV(a) {
  if (a.f < 0) fail('SQRT_NEG');
  if (a.isQ) {
    const q = a.q; if (q.n === 0n) return a; const m = q.n * q.d, s = iroot(m, 2); if (s * s === m) return V.of(Q.of(s, q.d));
    if (m < 1000000000000n) { let r = Number(m), o = 1, p = 2; while (p * p <= r) { while (r % (p * p) === 0) { r /= p * p; o *= p; } p++; } return V.exact([term(Q.of(o, q.d), BigInt(r))]); }
  } else { const t = one(a); if (t && t.r === 1n && t.k % 2 === 0) return mul(sqrtV(V.of(t.q)), V.exact([term(Q.of(1), 1n, t.k / 2)])); }
  return V.num(Math.sqrt(a.f));
}
function rootN(a, k) {
  if (k === 1) return a; if (k === 2) return sqrtV(a); if (a.f < 0) { if (k % 2 === 0) fail('ROOT_NEG'); return neg(rootN(neg(a), k)); }
  if (a.isQ && k < 1000) { const q = a.q, n = iroot(q.n, k), d = iroot(q.d, k), kb = BigInt(k); if (n ** kb === q.n && d ** kb === q.d) return V.of(Q.of(n, d)); }
  return V.num(k === 3 ? Math.cbrt(a.f) : a.f ** (1 / k));
}
function powI(a, e) {
  if (e < 0) return inv(powI(a, -e));
  if (a.ex && e <= 5000) { const big = Math.max(1, ...a.ex.map(t => t.q.bits)); if (big * e * (a.isQ ? 1 : 2) < LIMIT) { let r = V.of(1), x = a, n = e; while (n > 0) { if (n & 1) r = mul(r, x); n >>= 1; if (n > 0) x = mul(x, x); } return r; } }
  return V.num(a.f ** e);
}
function powV(a, c) {
  if (a.f === 0) { if (c.f === 0) fail('POW00'); if (c.f < 0) fail('DIV0'); return V.of(0); }
  if (c.isQ) {
    const q = c.q;
    if (q.d === 1n) { if (abs(q.n) < 1000000000n) return powI(a, Number(q.n)); }
    else if (q.d < 1000n && abs(q.n) < 100000n) { const d = Number(q.d), n = Number(q.n); if (a.f < 0 && d % 2 === 0) fail('ROOT_NEG'); const r = rootN(a, d); if (r.ex) return powI(r, n); return V.num(Math.abs(a.f) ** (n / d) * (a.f < 0 && n % 2 ? -1 : 1)); }
  }
  if (a.f < 0) fail('NOREAL'); return V.num(a.f ** c.f);
}
function rootV(k, a) { if (k.f === 0) fail('ROOT0'); if (k.isInt && Math.abs(k.f) < 1e6) { const r = rootN(a, Math.abs(k.f)); return k.f < 0 ? inv(r) : r; } return powV(a, inv(k)); }
function logV(base, a) {
  if (a.f <= 0) fail('LOG'); if (base.f <= 0 || base.f === 1) fail('LOGBASE'); const f = Math.log(a.f) / Math.log(base.f);
  if (a.isQ && base.isQ && Math.abs(f) < 2000) for (let q = 1; q <= 12; q++) { const p = Math.round(f * q); if (Math.abs(f * q - p) < 1e-9) { const l = powI(base, p), r = powI(a, q); if (l.isQ && r.isQ && l.q.n === r.q.n && l.q.d === r.q.d) return V.of(Q.of(p, q)); break; } }
  return V.num(base.f === 10 ? Math.log10(a.f) : f);
}
function lnV(a) { if (a.f <= 0) fail('LOG'); if (a.f === 1 && a.isQ) return V.of(0); const f = Math.log(a.f), r = Math.round(f); return !a.ex && r !== 0 && Math.abs(f - r) < 1e-14 * Math.abs(r) ? V.of(r) : V.num(f); }
function fact(a) { if (!a.isInt || a.f < 0) fail('FACT'); if (a.f > 170) fail('BIG'); let r = 1n; for (let i = 2n; i <= a.q.n; i++) r *= i; return V.of(Q.of(r)); }
function perm(n, r, comb) { if (!n.isInt || !r.isInt || r.f < 0 || n.f < r.f) fail('NCR'); const k = comb ? Math.min(r.f, n.f - r.f) : r.f; if (k > 2000) fail('BIG'); let x = 1n, d = 1n; for (let i = 0n; i < BigInt(k); i++) { x *= n.q.n - i; if (comb) d *= i + 1n; } return V.of(Q.of(x, d)); }
const T = (n, d, r = 1n) => term(Q.of(n, d), r), SIN = { 0: [], 15: [T(1, 4, 6n), T(-1, 4, 2n)], 30: [T(1, 2)], 45: [T(1, 2, 2n)], 60: [T(1, 2, 3n)], 75: [T(1, 4, 6n), T(1, 4, 2n)], 90: [T(1, 1)] };
function degOf(a, deg) { const x = a.ex; if (!x) return null; if (!x.length) return Q.of(0); if (deg) return a.isQ ? a.q : null; const t = one(a); return t && t.k === 1 && t.r === 1n ? t.q.mul(Q.of(180)) : null; }
const mod = (a, m) => ((a % m) + m) % m;
function sinDeg(q) { if (q.d !== 1n) return null; let d = Number(mod(q.n, 360n)), s = 1; if (d >= 180) { d -= 180; s = -1; } if (d > 90) d = 180 - d; if (!SIN[d]) return null; const v = V.exact(SIN[d]); return s < 0 ? neg(v) : v; }
const rad = (a, deg, q) => !deg ? a.f : q ? Q.of(mod(q.n, q.d * 360n), q.d).num() * Math.PI / 180 : (a.f % 360) * Math.PI / 180;
function trig(fn, a, deg) {
  const q = degOf(a, deg);
  if (q) { const s = sinDeg(q), c = sinDeg(Q.of(90).add(q.neg())); if (fn === 'sin' && s) return s; if (fn === 'cos' && c) return c; if (fn === 'tan' && c) { if (c.f === 0) fail('TAN'); if (s) return div(s, c); } }
  return V.num(Math[fn](rad(a, deg, q)));
}
function atrig(fn, a, deg) {
  const base = fn.slice(1); if (base !== 'tan' && Math.abs(a.f) > 1) fail('ATRIG');
  if (a.ex) for (let d = base === 'cos' ? 0 : -90; d <= (base === 'cos' ? 180 : 90); d += 15) { if (base === 'tan' && Math.abs(d) === 90) continue; const v = trig(base, V.of(d), true); if (Math.abs(v.f - a.f) < 1e-9) { const z = sub(v, a).ex; if (z && !z.length) return deg ? V.of(d) : V.exact(d === 0 ? [] : [term(Q.of(d, 180), 1n, 1)]); } }
  const r = Math[fn](a.f); return V.num(deg ? r * 180 / Math.PI : r);
}

/* ---------- 解析 ---------- */
function evaluate(row, x = {}) {
  const c = row.c, deg = x.deg !== false; let i = 0;
  const at = v => i < c.length && c[i].is(v), slot = (n, k) => evaluate(n.s[k], x), close = () => { if (at(')')) i++; else if (i < c.length) fail('SYNTAX'); };
  const starts = () => i < c.length && c[i].t !== 'POW' && c[i].t !== 'SCI' && !c[i].is('+−×÷)CP!%');
  function expr() { let l = mulDiv(); while (at('+') || at('−')) { const m = at('−'), from = ++i; let r = mulDiv(); if (x.pct && c[i - 1].is('%') && i - 1 > from && c.slice(from, i - 1).every(n => n.is('0123456789.'))) r = mul(l, r); l = m ? sub(l, r) : add(l, r); } return l; }
  function mulDiv() { let l = impl(); while (at('×') || at('÷')) { const d = at('÷'); i++; const r = impl(); l = d ? div(l, r) : mul(l, r); } return l; }
  function impl() { let l = comb(); while (starts()) l = mul(l, comb()); return l; }
  function comb() { let l = unary(); while (at('C') || at('P')) { const k = at('C'); i++; l = perm(l, unary(), k); } return l; }
  function unary() { if (at('−')) { i++; return neg(unary()); } if (at('+')) { i++; return unary(); } return post(); }
  function post() {
    if (i < c.length && c[i].t === 'POW') fail('SYNTAX'); let v = i < c.length && c[i].t === 'SCI' ? V.of(1) : prim();
    for (; i < c.length; i++) { const n = c[i]; if (n.t === 'POW') v = powV(v, slot(n, 0)); else if (n.t === 'SCI') v = mul(v, powV(V.of(10), slot(n, 0))); else if (n.is('!')) v = fact(v); else if (n.is('%')) v = div(v, V.of(100)); else return v; }
    return v;
  }
  function prim() {
    if (i >= c.length) fail('SYNTAX'); const n = c[i];
    if (n.t === 'CH') {
      if (n.is('0123456789.')) { let s = ''; while (i < c.length && c[i].is('0123456789.')) s += c[i++].v; const p = s.split('.'); if (p.length > 2 || s === '.') fail('DOT'); const f = p[1] || ''; return V.of(Q.of(BigInt((p[0] || '0') + f), 10n ** BigInt(f.length))); }
      i++; if (n.v === 'π') return PI; if (n.v === 'e') return V.num(Math.E); if (n.v === '(') { const v = expr(); close(); return v; } fail('SYNTAX');
    }
    i++;
    switch (n.t) {
      case 'VAR': return x.ans || V.of(0);
      case 'FN': { const a = expr(); close(); return n.v === 'ln' ? lnV(a) : n.v === 'log' ? logV(V.of(10), a) : n.v[0] === 'a' ? atrig(n.v, a, deg) : trig(n.v, a, deg); }
      case 'FRAC': return div(slot(n, 0), slot(n, 1));
      case 'MIXED': { const w = slot(n, 0), f = div(slot(n, 1), slot(n, 2)); return w.f < 0 ? sub(w, f) : add(w, f); }
      case 'SQRT': return sqrtV(slot(n, 0)); case 'ROOT': return rootV(slot(n, 0), slot(n, 1)); case 'LOGB': return logV(slot(n, 0), slot(n, 1));
      case 'ABS': { const v = slot(n, 0); return v.f < 0 ? neg(v) : v; }
    }
    fail('SYNTAX');
  }
  if (!c.length) fail('SYNTAX'); const v = expr(); if (i < c.length) fail(at(')') ? 'PAREN' : 'SYNTAX'); return v;
}

/* ---------- 结果的写法 ---------- */
const S = 12, trim0 = s => s.includes('.') ? s.replace(/0+$/, '').replace(/\.$/, '') : s, group = (s, on) => { if (!on) return s; const p = s.split('.'); p[0] = p[0].replace(/\B(?=(\d{3})+$)/g, ','); return p.join('.'); };
/** 双精度数换成一模一样的分数 */
function fromDouble(a) { let e = 0; while (!Number.isInteger(a)) { a *= 2; e++; } return new Q(BigInt(a), 1n << BigInt(e)); }
/** 分数四舍五入到小数后 k 位（k 可以是负的），返回 整数、k */
const roundAt = (q, k) => { const n = k >= 0 ? q.n * 10n ** BigInt(k) : q.n, d = k >= 0 ? q.d : q.d * 10n ** BigInt(-k); return (2n * n + d) / (2n * d); };
const plain = (u, k) => { let s = u.toString(); if (k <= 0) return s + '0'.repeat(-k); s = s.padStart(k + 1, '0'); return s.slice(0, -k) + '.' + s.slice(-k); };
function decimal(v, fix = -1, sep = false) {
  if (v.f === 0) return chars(fix > 0 ? '0.' + '0'.repeat(fix) : '0');
  const a = Math.abs(v.f), sg = v.f < 0 ? '−' : ''; if (v.isInt && a < 1e15) return chars(sg + group(abs(v.q.n) + (fix > 0 ? '.' + '0'.repeat(fix) : ''), sep));
  const q = v.isQ ? new Q(abs(v.q.n), v.q.d) : fromDouble(a); let e = q.n.toString().length - q.d.toString().length; const ten = k => k >= 0 ? q.n >= q.d * 10n ** BigInt(k) : q.n * 10n ** BigInt(-k) >= q.d; while (ten(e + 1)) e++; while (!ten(e)) e--;
  let k = S - 1 - e, u = roundAt(q, k); if (u.toString().length > S) { e++; k--; u = roundAt(q, k); }
  if (e >= S || e < -6) { const ds = u.toString().padEnd(S, '0'); const m = fix >= 0 ? plain(roundAt(Q.of(u, 10n ** BigInt(S - 1)), fix), fix) : trim0(ds[0] + '.' + ds.slice(1)); return [...chars(sg + m), new Node('SCI', '', [chars(String(e).replace('-', '−'))])]; }
  if (fix >= 0) { const w = roundAt(v.isQ ? q : Q.of(u * (k < 0 ? 10n ** BigInt(-k) : 1n), k > 0 ? 10n ** BigInt(k) : 1n), fix); return chars((w === 0n ? '' : sg) + group(plain(w, fix), sep)); }
  return chars(sg + group(trim0(plain(u, k)), sep));
}
function exact(v, mixed) {
  const x = v.ex; if (!x || !x.length || x.length > 3 || x.some(t => t.k < 0 || t.k > 2)) return null;
  let l = 1n; for (const t of x) l = l / gcd(l, t.q.d) * t.q.d; const sgn = n => n > 0n ? 1 : n < 0n ? -1 : 0;
  const ts = x.map(t => ({ n: t.q.n * (l / t.q.d), r: t.r, k: t.k })).sort((a, b) => sgn(b.n) - sgn(a.n) || b.k - a.k || sgn(b.r - a.r)), lead = ts.findIndex(t => t.r === 1n && t.k === 0 && t.n > 0n);
  if (ts.length > 1 && lead > 0) ts.unshift(ts.splice(lead, 1)[0]); if (ts.reduce((s, t) => s + String(t.n).length + (t.r > 1n ? String(t.r).length : 0), String(l).length) > 13) return null;
  const one = (t, first, bare) => { const o = [], a = abs(t.n), pl = t.r === 1n && t.k === 0; if (t.n < 0n) { if (!(first && bare)) o.push(ch('−')); } else if (!first) o.push(ch('+')); if (a !== 1n || pl) o.push(...chars(String(a))); if (t.r > 1n) o.push(new Node('SQRT', '', [chars(String(t.r))])); if (t.k > 0) { o.push(ch('π')); if (t.k > 1) o.push(new Node('POW', '', [chars(String(t.k))])); } return o; };
  if (l === 1n) return ts.flatMap((t, i) => one(t, i === 0)); const single = ts.length === 1, h = ts[0], out = []; if (single && h.n < 0n) out.push(ch('−')); const a = abs(h.n);
  if (mixed && single && h.r === 1n && h.k === 0 && a > l) { out.push(new Node('MIXED', '', [chars(String(a / l)), chars(String(a % l)), chars(String(l))])); return out; }
  out.push(new Node('FRAC', '', [ts.flatMap((t, i) => one(t, i === 0, single)), chars(String(l))])); return out;
}
function forms(v, fix = -1, sep = false) { const o = [], e = v.isInt ? null : exact(v, false); if (e) { o.push({ kind: 'exact', c: e }); if (v.isQ && Math.abs(v.f) > 1) o.push({ kind: 'mixed', c: exact(v, true) }); } o.push({ kind: 'dec', c: decimal(v, fix, sep) }); return o; }

/* ---------- 编辑 ---------- */
class Editor {
  constructor() { this.reset(); }
  get empty() { return !this.root.c.length; }
  reset(c = []) { this.root = rowOf(c); this.row = this.root; this.i = this.root.c.length; }
  ins(n) { this.row.put(this.i++, n); return n; }
  into(n, k, end) { this.row = n.s[k]; this.i = end ? this.row.c.length : 0; }
  type(s) { for (const x of s) this.ins(ch(x)); }
  take(j) { const g = this.row.c.splice(j, this.i - j); this.i = j; return g; }
  grab() { const c = this.row.c; let j = this.i, d = 0; while (j > 0) { const n = c[j - 1]; if (n.is(')')) d++; else if (n.is('(') || n.t === 'FN') { if (!d) break; d--; } else if (!d && n.is('+−×÷CP')) break; j--; } return d ? [] : this.take(j); }
  struct(t) { let g = []; if (t === 'FRAC') g = this.grab(); const n = this.ins(new Node(t)); g.forEach((x, k) => n.s[0].put(k, x)); this.into(n, g.length ? 1 : 0); }
  power(s = '') { this.into(this.ins(new Node('POW')), 0); if (s) { this.type(s); this.out(); } }
  out() { const n = this.row.up; if (!n) return; this.row = n.at; this.i = this.row.c.indexOf(n) + 1; }
  left() { if (this.i > 0) { const n = this.row.c[this.i - 1]; if (n.s.length) this.into(n, n.s.length - 1, true); else this.i--; return; } const u = this.row.up; if (!u) return; if (this.row.k > 0) this.into(u, this.row.k - 1, true); else { this.row = u.at; this.i = this.row.c.indexOf(u); } }
  right() { if (this.i < this.row.c.length) { const n = this.row.c[this.i]; if (n.s.length) this.into(n, 0); else this.i++; return; } const u = this.row.up; if (!u) return; if (this.row.k < u.s.length - 1) this.into(u, this.row.k + 1); else this.out(); }
  back() {
    if (this.i > 0) { const n = this.row.c[this.i - 1]; if (n.s.some(r => r.c.length)) return this.into(n, n.s.length - 1, true); this.row.c.splice(--this.i, 1); return; }
    const u = this.row.up; if (!u) return; if (this.row.k > 0 && this.row.c.length) return this.into(u, this.row.k - 1, true);
    const p = u.at, j = p.c.indexOf(u), before = u.s.slice(0, this.row.k).reduce((s, r) => s + r.c.length, 0), all = u.s.flatMap(r => r.c); p.c.splice(j, 1); all.forEach((x, k) => p.put(j + k, x)); this.row = p; this.i = j + before;
  }
  /** 存一份，编号照旧，还原后画面上没变的字不会跳 */
  save() { let at = null; const cp = (r, up) => { const q = new Row(up, r.k, r.id); r.c.forEach(n => { const m = new Node(n.t, n.v, [], n.id); m.s = n.s.map(x => cp(x, m)); q.put(q.c.length, m); }); if (r === this.row) at = q; return q; }; const root = cp(this.root, null); return { root, row: at, i: this.i }; }
  load(m) { this.root = m.root; this.row = m.row; this.i = m.i; const s = this.save(); this.root = s.root; this.row = s.row; }
}

/* ---------- 排版 ---------- */
const ASC = .77, DSC = .13, AXIS = .345, FN = { asin: 'sin', acos: 'cos', atan: 'tan' };
function lay(row, z, m, label = false) {
  const b = { w: 0, a: z * ASC, d: z * DSC, items: [], carets: [] }, c = row.c, box = [], open = [];
  const mv = (o, x, y) => { for (const t of o.items) { t.x += x; t.y += y; b.items.push(t); } for (const t of o.carets) { t.x += x; t.y += y; b.carets.push(t); } };
  const text = (n, p, s, x, y, q, op) => b.items.push({ key: n.id + p + s, k: 'T', x, y, z: q, s, op }), paren = (n, k, x) => { const t = { key: n.id + k, k, x, y: 0, w: z * .22, h: 0, z }; b.items.push(t); return t; }, ph = (k, x) => b.items.push({ key: k, k: 'B', x: x + z * .05, y: -z * .72, w: z * .5, h: z * .76, z });
  const fit = (t, a, d) => { a = Math.max(a, z * ASC); d = Math.max(d, z * DSC); t.y = -a - z * .02; t.h = a + d + z * .04; }, low = (f, min) => label ? z * f : Math.max(z * f, min); let x = 0;
  if (!c.length && row.up) { b.w = z * .6; ph('b' + row.id, 0); }
  c.forEach((n, i) => {
    b.carets.push({ row, i, x, y: 0, z }); const pv = c[i - 1]; let a = z * ASC, d = z * DSC; const th = Math.max(1.6, z * .055), sb = (k, q) => lay(n.s[k], q, m, label);
    switch (n.t) {
      case 'CH':
        if (n.v === '(') { open.push([paren(n, 'L', x + z * .06), i]); x += z * .34; }
        else if (n.v === ')') { const o = open.pop(); let aa = 0, dd = 0; if (o) for (let j = o[1] + 1; j < i; j++) { aa = Math.max(aa, box[j][0]); dd = Math.max(dd, box[j][1]); } fit(paren(n, 'R', x + z * .06), aa, dd); if (o) fit(o[0], aa, dd); a = Math.max(aa, a); d = Math.max(dd, d); x += z * .34; }
        else { const op = n.is('+−×÷'), un = n.is('+−') && (!pv || pv.is('+−×÷(') || pv.t === 'FN'), sp = label ? 0 : op ? (un ? .02 : .2) * z : 0; text(n, '', n.v, x + sp, 0, z, op); x += m(n.v) * z + sp * 2; }
        break;
      case 'VAR': text(n, '', n.v, x + z * .04, 0, z, true); x += m(n.v) * z + z * .08; break;
      case 'FN': { const s = FN[n.v] || n.v; if (pv) x += z * .06; text(n, '', s, x, 0, z); x += m(s) * z; if (FN[n.v]) { text(n, 'i', '−1', x + z * .03, -z * .42, z * .5); x += m('−1') * z * .5 + z * .04; } open.push([paren(n, 'L', x + z * .06), i]); x += z * .34; break; }
      case 'FRAC': case 'MIXED': { const o = n.t === 'MIXED' ? 1 : 0; x += z * .06; if (o) { const w = sb(0, z); mv(w, x, 0); x += w.w + z * .08; a = Math.max(a, w.a); d = Math.max(d, w.d); } const q = low(.84, 17), u = sb(o, q), l = sb(o + 1, q), w = Math.max(u.w, l.w, z * .5) + z * .24, ax = -z * AXIS, gp = z * .13; mv(u, x + (w - u.w) / 2, ax - gp - u.d); mv(l, x + (w - l.w) / 2, ax + gp + l.a); b.items.push({ key: n.id + 'bar', k: 'H', x, y: ax - th / 2, w, h: th, z }); a = Math.max(a, -ax + gp + u.a + u.d); d = Math.max(d, ax + gp + l.a + l.d); x += w + z * .06; break; }
      case 'POW': case 'SCI': { let base = box[i - 1] && box[i - 1][0]; if (n.t === 'SCI') { const s = '×10'; text(n, '', s, x + z * .08, 0, z); x += m(s) * z + z * .12; base = z * ASC; } else if (base === undefined) { if (!label) { ph('p' + n.id, x); x += z * .6; } base = z * ASC; } const q = low(.62, 15), e = sb(0, q), up = Math.max(z * .4, base - q * .42); mv(e, x + z * .03, -up); x += e.w + z * .07; a = up + e.a; d = Math.max(z * DSC, e.d - up); break; }
      case 'SQRT': case 'ROOT': { const rt = n.t === 'ROOT', r = sb(rt ? 1 : 0, z), hk = z * .5; let ix = 0; if (rt) { const q = sb(0, low(.5, 13)), lap = hk * (label ? .1 : .42), up = (r.a + r.d) * .5 - r.d + z * (label ? .2 : .1); ix = Math.max(0, q.w - lap); mv(q, x + Math.max(0, lap - q.w) + z * .02, -up); a = Math.max(a, up + q.a); } const top = r.a + z * .13; b.items.push({ key: n.id + 'rad', k: 'S', x: x + ix, y: -top, w: hk + r.w + z * .1, h: top + r.d, z }); mv(r, x + ix + hk + z * .02, 0); x += ix + hk + r.w + z * .16; a = Math.max(a, top + z * .04); d = Math.max(d, r.d); break; }
      case 'ABS': { const r = sb(0, z); for (const q of [0, 1]) b.items.push({ key: n.id + 'v' + q, k: 'H', x: x + z * .12 + q * (r.w + z * .16), y: -r.a - z * .03, w: th, h: r.a + r.d + z * .06, z }); mv(r, x + z * .2, 0); x += r.w + z * .46; a = r.a; d = r.d; break; }
      case 'LOGB': { text(n, '', 'log', x, 0, z); x += m('log') * z; const s = sb(0, low(.55, 14)); mv(s, x + z * .02, z * .24); x += s.w + z * .06; const r = sb(1, z); fit(paren(n, 'L', x + z * .04), r.a, r.d); mv(r, x + z * .3, 0); fit(paren(n, 'R', x + r.w + z * .34), r.a, r.d); x += r.w + z * .62; a = r.a; d = Math.max(r.d, z * .24 + s.d); break; }
    }
    box.push([a, d]); b.a = Math.max(b.a, a); b.d = Math.max(b.d, d);
  });
  for (const [t, i] of open) { let aa = 0, dd = 0; for (let j = i + 1; j < c.length; j++) { aa = Math.max(aa, box[j][0]); dd = Math.max(dd, box[j][1]); } fit(t, aa, dd); }
  if (c.length || !row.up) { b.carets.push({ row, i: c.length, x, y: 0, z }); b.w = x; } else b.carets.push({ row, i: 0, x: z * .3, y: 0, z });
  return b;
}
g.Calc = { ERR, CalcError, Node, Row, ch, chars, rowOf, toText, evaluate, forms, Editor, lay, V };
})(typeof window === 'undefined' ? globalThis : window);
