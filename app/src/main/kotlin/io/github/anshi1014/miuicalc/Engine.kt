package io.github.anshi1014.miuicalc

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/** 计算核心：精确分数、根式和 π；算不出精确值时退回小数。 */
enum class Err(val zh: String, val en: String) {
    SYNTAX("算式还没写完整", "The expression isn't finished"),
    DIV0("不能除以 0", "Can't divide by 0"),
    DOT("小数点写错了", "Check the decimal point"),
    PAREN("右括号多了一个", "There's an extra closing bracket"),
    NOREAL("这个算式没有实数结果", "This has no real result"),
    BIG("结果太大了", "The result is too large"),
    SQRT_NEG("负数不能开平方", "Can't take the square root of a negative number"),
    ROOT_NEG("负数不能开偶次方", "Can't take an even root of a negative number"),
    ROOT0("不能开 0 次方", "The root index can't be 0"),
    POW00("0 的 0 次方没有定义", "0 to the power of 0 is undefined"),
    LOG("对数里的数要大于 0", "Logarithms need a number above 0"),
    LOGBASE("对数的底数要大于 0 且不等于 1", "The log base must be above 0 and not 1"),
    FACT("阶乘只能用在 0 或正整数", "Factorials need 0 or a positive whole number"),
    NCR("nCr 和 nPr 要用正整数，而且 n 不小于 r", "nCr and nPr need whole numbers with n at least r"),
    TAN("tan 在这个角度没有定义", "tan is undefined at this angle"),
    ATRIG("反三角函数的数要在 -1 到 1 之间", "Inverse sin and cos need a number from -1 to 1"),
}
class CalcError(val e: Err) : Exception(e.zh)
private fun fail(e: Err): Nothing = throw CalcError(e)

private val O = BigInteger.ZERO
private val I = BigInteger.ONE
private val TEN = BigInteger.TEN
private fun b(n: Long) = BigInteger.valueOf(n)

class Q private constructor(val n: BigInteger, val d: BigInteger) {
    operator fun plus(o: Q) = of(n * o.d + o.n * d, d * o.d)
    operator fun times(o: Q) = of(n * o.n, d * o.d)
    operator fun unaryMinus() = Q(n.negate(), d)
    val bits get() = max(n.bitLength(), d.bitLength())
    fun num(): Double {
        if (bits < 1000) return n.toDouble() / d.toDouble()
        val sh = n.abs().bitLength() - d.bitLength() - 64
        val x = if (sh >= 0) n / d.shiftLeft(sh) else n.shiftLeft(-sh) / d
        return x.toDouble() * 2.0.pow(sh)
    }
    companion object {
        fun of(n: BigInteger, d: BigInteger = I): Q {
            if (d.signum() == 0) fail(Err.DIV0)
            val g = n.gcd(d).let { if (d.signum() < 0) it.negate() else it }
            return Q(n / g, d / g)
        }
        fun of(n: Long, d: Long = 1) = of(b(n), b(d))
    }
}

/** 一项 q·√r·π^k */
class Term(val q: Q, val r: BigInteger = I, val k: Int = 0)
private const val LIMIT = 6000

private fun norm(ts: List<Term>): List<Term>? {
    val m = LinkedHashMap<Pair<BigInteger, Int>, Term>()
    for (t in ts) { val key = t.r to t.k; val o = m[key]; m[key] = if (o == null) t else Term(o.q + t.q, t.r, t.k) }
    val out = m.values.filter { it.q.n.signum() != 0 }
    return if (out.size > 6 || out.any { it.q.bits > LIMIT }) null else out
}

class V private constructor(val ex: List<Term>?, val f: Double) {
    val isQ get() = ex != null && (ex.isEmpty() || (ex.size == 1 && ex[0].r == I && ex[0].k == 0))
    val q: Q get() = if (ex!!.isEmpty()) Q.of(0) else ex[0].q
    val isInt get() = isQ && q.d == I

    companion object {
        fun ex(t: List<Term>) = chk(t, t.sumOf { it.q.num() * sqrt(it.r.toDouble()) * PI.pow(it.k) })
        fun num(f: Double) = chk(null, f)
        private fun chk(t: List<Term>?, f: Double): V { if (f.isNaN()) fail(Err.NOREAL); if (f.isInfinite()) fail(Err.BIG); return V(t, f) }
        fun of(q: Q) = ex(if (q.n.signum() == 0) emptyList() else listOf(Term(q)))
        fun of(n: Long) = of(Q.of(n))
        val pi = ex(listOf(Term(Q.of(1), I, 1)))
        val e = num(Math.E)
    }
}

object Engine {
    class Ctx(val deg: Boolean = true, val ans: V? = null, val vars: Map<String, V> = emptyMap(), val dailyPct: Boolean = false)

    fun add(a: V, c: V): V {
        if (a.ex != null && c.ex != null) norm(a.ex + c.ex)?.let { return V.ex(it) }
        var f = a.f + c.f; if (abs(f) < 1e-14 * max(abs(a.f), abs(c.f))) f = 0.0
        return V.num(f)
    }
    fun neg(a: V) = if (a.ex != null) V.ex(a.ex.map { Term(-it.q, it.r, it.k) }) else V.num(-a.f)
    fun sub(a: V, c: V) = add(a, neg(c))
    fun mul(a: V, c: V): V {
        if (a.ex != null && c.ex != null) {
            val ts = a.ex.flatMap { x -> c.ex.map { y -> val g = x.r.gcd(y.r); Term(x.q * y.q * Q.of(g), (x.r / g) * (y.r / g), x.k + y.k) } }
            norm(ts)?.let { return V.ex(it) }
        }
        return V.num(a.f * c.f)
    }
    private fun inv(a: V): V {
        val x = a.ex
        if (x != null) {
            if (x.isEmpty()) fail(Err.DIV0)
            if (x.size == 1) { val t = x[0]; return V.ex(listOf(Term(Q.of(t.q.d, t.q.n * t.r), t.r, -t.k))) }
            if (x.size == 2 && x[0].k == x[1].k) { // 分母有理化
                val c = V.ex(listOf(x[0], Term(-x[1].q, x[1].r, x[1].k))); val d = mul(a, c)
                if (d.ex != null && d.ex.size == 1) return mul(c, inv(d))
            }
        }
        if (a.f == 0.0) fail(Err.DIV0)
        return V.num(1 / a.f)
    }
    fun div(a: V, c: V) = mul(a, inv(c))

    private fun iroot(n: BigInteger, k: Int): BigInteger {
        if (n < b(2)) return n
        val kb = b(k.toLong()); var x = I.shiftLeft(ceil(n.bitLength().toDouble() / k).toInt())
        while (true) { val y = ((kb - I) * x + n / x.pow(k - 1)) / kb; if (y >= x) return x; x = y }
    }
    private fun sqrtV(a: V): V {
        if (a.f < 0) fail(Err.SQRT_NEG)
        if (a.isQ) {
            val q = a.q; if (q.n.signum() == 0) return a
            val m = q.n * q.d; val s = iroot(m, 2)
            if (s * s == m) return V.of(Q.of(s, q.d))
            if (m < b(1_000_000_000_000)) {
                var r = m.toLong(); var o = 1L; var p = 2L
                while (p * p <= r) { while (r % (p * p) == 0L) { r /= p * p; o *= p }; p++ }
                return V.ex(listOf(Term(Q.of(b(o), q.d), b(r))))
            }
        } else if (a.ex != null && a.ex.size == 1 && a.ex[0].r == I && a.ex[0].k % 2 == 0)
            return mul(sqrtV(V.of(a.ex[0].q)), V.ex(listOf(Term(Q.of(1), I, a.ex[0].k / 2))))
        return V.num(sqrt(a.f))
    }
    private fun rootN(a: V, k: Int): V {
        if (k == 1) return a; if (k == 2) return sqrtV(a)
        if (a.f < 0) { if (k % 2 == 0) fail(Err.ROOT_NEG); return neg(rootN(neg(a), k)) }
        if (a.isQ && k < 1000) { val q = a.q; val n = iroot(q.n, k); val d = iroot(q.d, k); if (n.pow(k) == q.n && d.pow(k) == q.d) return V.of(Q.of(n, d)) }
        return V.num(if (k == 3) Math.cbrt(a.f) else a.f.pow(1.0 / k))
    }
    private fun powI(a: V, e: Long): V {
        if (e < 0) return inv(powI(a, -e))
        if (a.ex != null && e <= 5000) {
            val big = max(1, a.ex.maxOfOrNull { it.q.bits } ?: 1)
            if (big * e * (if (a.isQ) 1 else 2) < LIMIT) {
                var r = V.of(1); var x = a; var n = e
                while (n > 0) { if (n and 1L == 1L) r = mul(r, x); n = n shr 1; if (n > 0) x = mul(x, x) }
                return r
            }
        }
        return V.num(a.f.pow(e.toDouble()))
    }
    private fun powV(a: V, c: V): V {
        if (a.f == 0.0) { if (c.f == 0.0) fail(Err.POW00); if (c.f < 0) fail(Err.DIV0); return V.of(0) }
        if (c.isQ) {
            val q = c.q
            if (q.d == I) { if (q.n.abs() < b(1_000_000_000)) return powI(a, q.n.toLong()) }
            else if (q.d < b(1000) && q.n.abs() < b(100_000)) {
                val d = q.d.toInt(); if (a.f < 0 && d % 2 == 0) fail(Err.ROOT_NEG)
                val r = rootN(a, d); if (r.ex != null) return powI(r, q.n.toLong())
                return V.num(abs(a.f).pow(q.n.toDouble() / d) * if (a.f < 0 && q.n.testBit(0)) -1 else 1)
            }
        }
        if (a.f < 0) fail(Err.NOREAL)
        return V.num(a.f.pow(c.f))
    }
    private fun rootV(k: V, a: V): V {
        if (k.f == 0.0) fail(Err.ROOT0)
        if (k.isInt && abs(k.f) < 1e6) { val r = rootN(a, abs(k.f).toInt()); return if (k.f < 0) inv(r) else r }
        return powV(a, inv(k))
    }
    private fun logV(base: V, a: V): V {
        if (a.f <= 0) fail(Err.LOG); if (base.f <= 0 || base.f == 1.0) fail(Err.LOGBASE)
        val f = ln(a.f) / ln(base.f)
        if (a.isQ && base.isQ && abs(f) < 2000) for (q in 1L..12L) {
            val p = Math.round(f * q)
            if (abs(f * q - p) < 1e-9) {
                val l = powI(base, p); val r = powI(a, q)
                if (l.isQ && r.isQ && l.q.n == r.q.n && l.q.d == r.q.d) return V.of(Q.of(p, q))
                break
            }
        }
        return V.num(if (base.f == 10.0) Math.log10(a.f) else f)
    }
    private fun lnV(a: V): V {
        if (a.f <= 0) fail(Err.LOG); if (a.f == 1.0 && a.isQ) return V.of(0)
        val f = ln(a.f); val r = Math.round(f)
        return if (a.ex == null && r != 0L && abs(f - r) < 1e-14 * abs(r)) V.of(r) else V.num(f)
    }
    private fun fact(a: V): V {
        if (!a.isInt || a.f < 0) fail(Err.FACT); if (a.f > 170) fail(Err.BIG)
        var r = I; for (i in 2..a.f.toLong()) r *= b(i); return V.of(Q.of(r))
    }
    private fun perm(n: V, r: V, comb: Boolean): V {
        if (!n.isInt || !r.isInt || r.f < 0 || n.f < r.f) fail(Err.NCR)
        val k = if (comb) min(r.f, n.f - r.f) else r.f; if (k > 2000) fail(Err.BIG)
        var x = I; var d = I; val nn = n.q.n
        for (i in 0 until k.toLong()) { x *= nn - b(i); if (comb) d *= b(i + 1) }
        return V.of(Q.of(x, d))
    }

    /* 三角函数 */
    private fun t(n: Long, d: Long, r: Long = 1) = Term(Q.of(n, d), b(r))
    private val SIN = mapOf(0 to listOf(), 15 to listOf(t(1, 4, 6), t(-1, 4, 2)), 30 to listOf(t(1, 2)), 45 to listOf(t(1, 2, 2)), 60 to listOf(t(1, 2, 3)), 75 to listOf(t(1, 4, 6), t(1, 4, 2)), 90 to listOf(t(1, 1)))
    private fun degOf(a: V, deg: Boolean): Q? {
        val x = a.ex ?: return null; if (x.isEmpty()) return Q.of(0)
        if (deg) return if (a.isQ) a.q else null
        return if (x.size == 1 && x[0].k == 1 && x[0].r == I) x[0].q * Q.of(180) else null
    }
    private fun sinDeg(q: Q): V? {
        if (q.d != I) return null
        var d = q.n.mod(b(360)).toInt(); var s = 1
        if (d >= 180) { d -= 180; s = -1 }; if (d > 90) d = 180 - d
        val v = V.ex(SIN[d] ?: return null); return if (s < 0) neg(v) else v
    }
    private fun rad(a: V, deg: Boolean, q: Q?): Double =
        if (!deg) a.f else if (q != null) Q.of(q.n.mod(q.d * b(360)), q.d).num() * PI / 180 else (a.f % 360) * PI / 180
    private fun trig(fn: String, a: V, deg: Boolean): V {
        val q = degOf(a, deg)
        if (q != null) {
            val s = sinDeg(q); val c = sinDeg(Q.of(90) + -q)
            if (fn == "sin" && s != null) return s; if (fn == "cos" && c != null) return c
            if (fn == "tan" && c != null) { if (c.f == 0.0) fail(Err.TAN); if (s != null) return div(s, c) }
        }
        val r = rad(a, deg, q); return V.num(when (fn) { "sin" -> kotlin.math.sin(r); "cos" -> kotlin.math.cos(r); else -> kotlin.math.tan(r) })
    }
    private fun atrig(fn: String, a: V, deg: Boolean): V {
        val base = fn.drop(1)
        if (base != "tan" && abs(a.f) > 1) fail(Err.ATRIG)
        if (a.ex != null) for (d in (if (base == "cos") 0..180 else -90..90) step 15) {
            if (base == "tan" && abs(d) == 90) continue
            val v = trig(base, V.of(d.toLong()), true)
            if (abs(v.f - a.f) < 1e-9 && sub(v, a).ex?.isEmpty() == true) return if (deg) V.of(d.toLong()) else V.ex(if (d == 0) emptyList() else listOf(Term(Q.of(d.toLong(), 180), I, 1)))
        }
        val r = when (base) { "sin" -> kotlin.math.asin(a.f); "cos" -> kotlin.math.acos(a.f); else -> kotlin.math.atan(a.f) }
        return V.num(if (deg) r * 180 / PI else r)
    }

    /* 解析 */
    fun evaluate(row: Row, ctx: Ctx = Ctx()): V = Parser(row.c, ctx).all()

    private class Parser(val c: List<Node>, val x: Ctx) {
        var i = 0
        fun at(v: Char) = i < c.size && c[i].isCh(v.toString())
        fun slot(n: Node, k: Int) = evaluate(n.s[k], x)
        fun all(): V { if (c.isEmpty()) fail(Err.SYNTAX); val v = expr(); if (i < c.size) fail(if (at(')')) Err.PAREN else Err.SYNTAX); return v }
        fun starts() = i < c.size && c[i].t != T.POW && c[i].t != T.SCI && !c[i].isCh("+−×÷)CP!%")
        fun expr(): V {
            var l = term()
            while (at('+') || at('−')) {
                val m = at('−'); val from = ++i; var r = term()
                if (x.dailyPct && c[i - 1].isCh("%") && i - 1 > from && c.subList(from, i - 1).all { it.isCh("0123456789.") }) r = mul(l, r)
                l = if (m) sub(l, r) else add(l, r)
            }
            return l
        }
        fun term(): V { var l = impl(); while (at('×') || at('÷')) { val d = at('÷'); i++; val r = impl(); l = if (d) div(l, r) else mul(l, r) }; return l }
        fun impl(): V { var l = comb(); while (starts()) l = mul(l, comb()); return l }
        fun comb(): V { var l = unary(); while (at('C') || at('P')) { val k = at('C'); i++; l = perm(l, unary(), k) }; return l }
        fun unary(): V { if (at('−')) { i++; return neg(unary()) }; if (at('+')) { i++; return unary() }; return post() }
        fun post(): V {
            if (i < c.size && c[i].t == T.POW) fail(Err.SYNTAX)
            var v = if (i < c.size && c[i].t == T.SCI) V.of(1) else prim()
            while (i < c.size) {
                val n = c[i]
                v = when {
                    n.t == T.POW -> powV(v, slot(n, 0))
                    n.t == T.SCI -> mul(v, powV(V.of(10), slot(n, 0)))
                    n.isCh("!") -> fact(v)
                    n.isCh("%") -> div(v, V.of(100))
                    else -> return v
                }
                i++
            }
            return v
        }
        fun close() { if (at(')')) i++ else if (i < c.size) fail(Err.SYNTAX) }
        fun prim(): V {
            if (i >= c.size) fail(Err.SYNTAX)
            val n = c[i]
            if (n.t == T.CH) {
                if (n.isCh("0123456789.")) {
                    val s = buildString { while (i < c.size && c[i].isCh("0123456789.")) append(c[i++].v) }
                    val p = s.split("."); if (p.size > 2 || s == ".") fail(Err.DOT)
                    val f = p.getOrElse(1) { "" }; return V.of(Q.of(BigInteger(p[0].ifEmpty { "0" } + f), TEN.pow(f.length)))
                }
                i++
                return when (n.v) { "π" -> V.pi; "e" -> V.e; "(" -> { val v = expr(); close(); v }; else -> fail(Err.SYNTAX) }
            }
            i++
            return when (n.t) {
                T.VAR -> if (n.v == "Ans") x.ans ?: V.of(0) else x.vars[n.v] ?: V.of(0)
                T.FN -> { val a = expr(); close(); when { n.v == "ln" -> lnV(a); n.v == "log" -> logV(V.of(10), a); n.v[0] == 'a' -> atrig(n.v, a, x.deg); else -> trig(n.v, a, x.deg) } }
                T.FRAC -> div(slot(n, 0), slot(n, 1))
                T.MIXED -> { val w = slot(n, 0); val f = div(slot(n, 1), slot(n, 2)); if (w.f < 0) sub(w, f) else add(w, f) }
                T.SQRT -> sqrtV(slot(n, 0))
                T.ROOT -> rootV(slot(n, 0), slot(n, 1))
                T.ABS -> { val v = slot(n, 0); if (v.f < 0) neg(v) else v }
                T.LOGB -> logV(slot(n, 0), slot(n, 1))
                else -> fail(Err.SYNTAX)
            }
        }
    }

    /* 结果显示 */
    private const val S = 12
    private fun group(s: String, on: Boolean): String {
        if (!on) return s; val p = s.split("."); val a = p[0].reversed().chunked(3).joinToString(",").reversed()
        return if (p.size > 1) a + "." + p[1] else a
    }
    private fun sci(m: String, e: Int) = chars(m) + Node(T.SCI, "", listOf(chars(e.toString().replace('-', '−'))))
    private fun trim0(s: String) = if ('.' in s) s.trimEnd('0').trimEnd('.') else s

    fun decimal(v: V, fix: Int = -1, sep: Boolean = false): List<Node> {
        if (v.f == 0.0) return chars(if (fix > 0) "0." + "0".repeat(fix) else "0")
        val a = abs(v.f); val sg = if (v.f < 0) "−" else ""
        if (v.isInt && a < 1e15) return chars(sg + group(v.q.n.abs().toString() + (if (fix > 0) "." + "0".repeat(fix) else ""), sep))
        val full = if (v.isQ) BigDecimal(v.q.n.abs()).divide(BigDecimal(v.q.d), MathContext(60, RoundingMode.HALF_UP)) else BigDecimal(a)
        val r = full.round(MathContext(S, RoundingMode.HALF_UP))
        val digs = r.unscaledValue().toString().padEnd(S, '0').take(S); val e = r.precision() - r.scale() - 1
        if (e >= S || e < -6) {
            val m = digs.take(1) + "." + digs.drop(1)
            return sci(sg + if (fix >= 0) BigDecimal(m).setScale(fix, RoundingMode.HALF_UP).toPlainString() else trim0(m), e)
        }
        if (fix >= 0) { val s = (if (v.isQ) full else r).setScale(fix, RoundingMode.HALF_UP); return chars((if (s.signum() == 0) "" else sg) + group(s.toPlainString(), sep)) }
        return chars(sg + group(trim0(r.toPlainString()), sep))
    }

    private fun exact(v: V, mixed: Boolean): List<Node>? {
        val x = v.ex; if (x.isNullOrEmpty()) return null
        if (x.size > 3 || x.any { it.k < 0 || it.k > 2 }) return null
        var l = I; for (t in x) l = l / l.gcd(t.q.d) * t.q.d
        class P(val n: BigInteger, val r: BigInteger, val k: Int)
        val ts = x.map { P(it.q.n * (l / it.q.d), it.r, it.k) }.sortedWith(compareByDescending<P> { it.n.signum() }.thenByDescending { it.k }.thenByDescending { it.r }).toMutableList()
        val lead = ts.indexOfFirst { it.r == I && it.k == 0 && it.n.signum() > 0 }; if (ts.size > 1 && lead > 0) ts.add(0, ts.removeAt(lead))
        if (ts.sumOf { it.n.toString().length + if (it.r > I) it.r.toString().length else 0 } + l.toString().length > 13) return null
        fun term(t: P, first: Boolean, noSign: Boolean = false): List<Node> = buildList {
            val a = t.n.abs(); val plain = t.r == I && t.k == 0
            if (t.n.signum() < 0) { if (!(first && noSign)) add(ch("−")) } else if (!first) add(ch("+"))
            if (a != I || plain) addAll(chars(a.toString()))
            if (t.r > I) add(Node(T.SQRT, "", listOf(chars(t.r.toString()))))
            if (t.k > 0) { add(ch("π")); if (t.k > 1) add(Node(T.POW, "", listOf(chars(t.k.toString())))) }
        }
        if (l == I) return ts.flatMapIndexed { i, t -> term(t, i == 0) }
        val single = ts.size == 1; val h = ts[0]; val out = ArrayList<Node>(); if (single && h.n.signum() < 0) out += ch("−")
        if (mixed && single && h.r == I && h.k == 0 && h.n.abs() > l) {
            val a = h.n.abs(); out += Node(T.MIXED, "", listOf(chars((a / l).toString()), chars((a % l).toString()), chars(l.toString()))); return out
        }
        out += Node(T.FRAC, "", listOf(ts.flatMapIndexed { i, t -> term(t, i == 0, single) }, chars(l.toString())))
        return out
    }

    class Form(val kind: String, val c: List<Node>)
    fun forms(v: V, fix: Int = -1, sep: Boolean = false): List<Form> = buildList {
        val e = if (v.isInt) null else exact(v, false)
        if (e != null) { add(Form("exact", e)); if (v.isQ && abs(v.f) > 1) add(Form("mixed", exact(v, true)!!)) }
        add(Form("dec", decimal(v, fix, sep)))
    }

    fun pack(v: V): String = v.ex?.joinToString(";", "x") { "${it.q.n},${it.q.d},${it.r},${it.k}" } ?: "f${v.f}"
    fun unpack(s: String): V = if (s[0] == 'f') V.num(s.drop(1).toDouble()) else
        V.ex(s.drop(1).split(";").filter { it.isNotEmpty() }.map { p -> val a = p.split(","); Term(Q.of(BigInteger(a[0]), BigInteger(a[1])), BigInteger(a[2]), a[3].toInt()) })
}
