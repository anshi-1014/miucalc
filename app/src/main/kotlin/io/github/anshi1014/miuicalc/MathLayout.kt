package io.github.anshi1014.miuicalc

import kotlin.math.max

/** 量文字宽度，返回字号为 1 时的宽度 */
fun interface Measure { fun w(s: String): Float }

enum class K { TEXT, BAR, LP, RP, RAD, BOX }
class Item(val key: String, val k: K, var x: Float, var y: Float, val w: Float, var h: Float, val z: Float, val s: String = "", val op: Boolean = false, var g: Int = 0)
class Caret(val row: Row, val i: Int, var x: Float, var y: Float, val z: Float)
/** a：基线以上的高度，d：基线以下的高度 */
class Box { var w = 0f; var a = 0f; var d = 0f; val items = ArrayList<Item>(); val carets = ArrayList<Caret>() }

private const val ASC = .77f
private const val DSC = .13f
const val AXIS = .345f
private val FNAME = mapOf("asin" to "sin", "acos" to "cos", "atan" to "tan")

/** key：给图元起名字，同名的图元会从旧位置动到新位置。label：键帽用，不限制最小字号。 */
fun lay(row: Row, z: Float, m: Measure, label: Boolean = false, path: String = "", key: ((Node, String) -> String)? = null): Box {
    val b = Box(); b.a = z * ASC; b.d = z * DSC
    val c = row.c; val box = ArrayList<FloatArray>(); class Open(val t: Item, val i: Int); val open = ArrayList<Open>()
    fun name(n: Node, p: String) = if (key != null) key(n, path) + p else "${n.id}$p"
    fun mv(o: Box, x: Float, y: Float) { for (t in o.items) { t.x += x; t.y += y; b.items += t }; for (t in o.carets) { t.x += x; t.y += y; b.carets += t } }
    fun text(n: Node, p: String, s: String, x: Float, y: Float, q: Float, op: Boolean = false) { b.items += Item(name(n, p + s), K.TEXT, x, y, 0f, 0f, q, s, op) }
    fun paren(n: Node, k: K, x: Float) = Item(name(n, k.name), k, x, 0f, z * .22f, 0f, z).also { b.items += it }
    fun ph(k: String, x: Float) { b.items += Item(k, K.BOX, x + z * .05f, -z * .72f, z * .5f, z * .76f, z) }
    fun fit(t: Item, a: Float, d: Float) { val aa = max(a, z * ASC); val dd = max(d, z * DSC); t.y = -aa - z * .02f; t.h = aa + dd + z * .04f }
    fun low(f: Float, min: Float) = if (label) z * f else max(z * f, min)
    var x = 0f
    if (c.isEmpty() && row.up != null) { b.w = z * .6f; ph("b${row.id}", 0f) }

    c.forEachIndexed { i, n ->
        b.carets += Caret(row, i, x, 0f, z)
        val pv = c.getOrNull(i - 1); var a = z * ASC; var d = z * DSC; val th = max(1.6f, z * .055f)
        fun sub(k: Int, q: Float) = lay(n.s[k], q, m, label, "$path/$i.$k", key)
        when (n.t) {
            T.CH -> when {
                n.v == "(" -> { open += Open(paren(n, K.LP, x + z * .06f), i); x += z * .34f }
                n.v == ")" -> {
                    val o = open.removeLastOrNull(); var aa = 0f; var dd = 0f; if (o != null) for (j in o.i + 1 until i) { aa = max(aa, box[j][0]); dd = max(dd, box[j][1]) }
                    fit(paren(n, K.RP, x + z * .06f), aa, dd); if (o != null) fit(o.t, aa, dd); a = max(aa, a); d = max(dd, d); x += z * .34f
                }
                else -> {
                    val op = n.isCh("+−×÷"); val un = n.isCh("+−") && (pv == null || pv.isCh("+−×÷(") || pv.t == T.FN); val cp = !label && n.isCh("CP")
                    val sp = when { label -> 0f; op -> (if (un) .02f else .2f) * z; cp -> .08f * z; else -> 0f }
                    text(n, "", n.v, x + sp, 0f, z, op || cp); x += m.w(n.v) * z + sp * 2
                }
            }
            T.VAR -> { text(n, "", n.v, x + z * .04f, 0f, z, true); x += m.w(n.v) * z + z * .08f }
            T.FN -> {
                val s = FNAME[n.v] ?: n.v; if (pv != null) x += z * .06f; text(n, "", s, x, 0f, z); x += m.w(s) * z
                if (n.v in FNAME) { text(n, "i", "−1", x + z * .03f, -z * .42f, z * .5f); x += m.w("−1") * z * .5f + z * .04f }
                open += Open(paren(n, K.LP, x + z * .06f), i); x += z * .34f
            }
            T.FRAC, T.MIXED -> {
                val o = if (n.t == T.MIXED) 1 else 0; x += z * .06f
                if (o == 1) { val w = sub(0, z); mv(w, x, 0f); x += w.w + z * .08f; a = max(a, w.a); d = max(d, w.d) }
                val q = low(.84f, 17f); val u = sub(o, q); val l = sub(o + 1, q); val w = max(max(u.w, l.w), z * .5f) + z * .24f; val ax = -z * AXIS; val g = z * .13f
                mv(u, x + (w - u.w) / 2, ax - g - u.d); mv(l, x + (w - l.w) / 2, ax + g + l.a)
                b.items += Item(name(n, "bar"), K.BAR, x, ax - th / 2, w, th, z)
                a = max(a, -ax + g + u.a + u.d); d = max(d, ax + g + l.a + l.d); x += w + z * .06f
            }
            T.POW, T.SCI -> {
                var base = box.getOrNull(i - 1)?.get(0)
                if (n.t == T.SCI) { val s = "×10"; text(n, "", s, x + z * .08f, 0f, z); x += m.w(s) * z + z * .12f; base = z * ASC }
                else if (base == null) { if (!label) { ph("p${n.id}", x); x += z * .6f }; base = z * ASC }
                val q = low(.62f, 15f); val e = sub(0, q); val up = max(z * .4f, base - q * .42f); mv(e, x + z * .03f, -up); x += e.w + z * .07f; a = up + e.a; d = max(z * DSC, e.d - up)
            }
            T.SQRT, T.ROOT -> {
                val r = sub(if (n.t == T.ROOT) 1 else 0, z); val hk = z * .5f; var ix = 0f
                if (n.t == T.ROOT) { val q = sub(0, low(.5f, 13f)); val lap = hk * if (label) .1f else .42f; ix = max(0f, q.w - lap); val up = (r.a + r.d) * .5f - r.d + z * if (label) .2f else .1f; mv(q, x + max(0f, lap - q.w) + z * .02f, -up); a = max(a, up + q.a) }
                val top = r.a + z * .13f; b.items += Item(name(n, "rad"), K.RAD, x + ix, -top, hk + r.w + z * .1f, top + r.d, z)
                mv(r, x + ix + hk + z * .02f, 0f); x += ix + hk + r.w + z * .16f; a = max(a, top + z * .04f); d = max(d, r.d)
            }
            T.ABS -> {
                val r = sub(0, z); for (q in 0..1) b.items += Item(name(n, "v$q"), K.BAR, x + z * .12f + q * (r.w + z * .16f), -r.a - z * .03f, th, r.a + r.d + z * .06f, z)
                mv(r, x + z * .2f, 0f); x += r.w + z * .46f; a = r.a; d = r.d
            }
            T.LOGB -> {
                text(n, "", "log", x, 0f, z); x += m.w("log") * z; val s = sub(0, low(.55f, 14f)); mv(s, x + z * .02f, z * .24f); x += s.w + z * .06f
                val r = sub(1, z); fit(paren(n, K.LP, x + z * .04f), r.a, r.d); mv(r, x + z * .3f, 0f); fit(paren(n, K.RP, x + r.w + z * .34f), r.a, r.d); x += r.w + z * .62f
                a = r.a; d = max(r.d, z * .24f + s.d)
            }
        }
        box += floatArrayOf(a, d); b.a = max(b.a, a); b.d = max(b.d, d)
    }
    for (o in open) { var aa = 0f; var dd = 0f; for (j in o.i + 1 until c.size) { aa = max(aa, box[j][0]); dd = max(dd, box[j][1]) }; fit(o.t, aa, dd) }
    if (c.isNotEmpty() || row.up == null) { b.carets += Caret(row, c.size, x, 0f, z); b.w = x } else b.carets += Caret(row, 0, z * .3f, 0f, z)
    return b
}
