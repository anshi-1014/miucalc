package io.github.anshi1014.miuicalc

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 磨砂玻璃的底色。整张背景先缩小、模糊、调色一次，存成一张小图；
 * 每块玻璃只是从这张图里切出自己位置的那一块，所以拖动时不用重新模糊。
 * 调色的三层和数值照 miuix 的 puredThinGlass、popupViewGlass（Apache 2.0）。
 */
object Frost {
    /** 高斯模糊，边缘用最外面一格延伸 */
    fun blur(src: IntArray, w: Int, h: Int, sigma: Float): IntArray {
        if (sigma < .2f) return src.copyOf()
        val n = ceil(sigma * 2.6f).toInt(); val k = FloatArray(2 * n + 1) { val d = (it - n) / sigma; exp(-.5f * d * d) }; val sum = k.sum(); for (i in k.indices) k[i] /= sum
        val pr = FloatArray(w + 2 * n); val pg = FloatArray(w + 2 * n); val pb = FloatArray(w + 2 * n); val mr = FloatArray(w * h); val mg = FloatArray(w * h); val mb = FloatArray(w * h); val out = IntArray(w * h)
        for (y in 0 until h) { val o = y * w
            for (x in 0 until w + 2 * n) { val c = src[o + min(max(x - n, 0), w - 1)]; pr[x] = (c shr 16 and 255).toFloat(); pg[x] = (c shr 8 and 255).toFloat(); pb[x] = (c and 255).toFloat() }
            for (x in 0 until w) { var r = 0f; var g = 0f; var b = 0f; for (i in 0..2 * n) { val q = k[i]; r += pr[x + i] * q; g += pg[x + i] * q; b += pb[x + i] * q }; mr[o + x] = r; mg[o + x] = g; mb[o + x] = b } }
        val sr = FloatArray(w); val sg = FloatArray(w); val sb = FloatArray(w)
        for (y in 0 until h) { sr.fill(0f); sg.fill(0f); sb.fill(0f)
            for (i in -n..n) { val o = min(max(y + i, 0), h - 1) * w; val q = k[i + n]; for (x in 0 until w) { sr[x] += mr[o + x] * q; sg[x] += mg[o + x] * q; sb[x] += mb[o + x] * q } }
            val o = y * w; for (x in 0 until w) out[o + x] = (0xFF shl 24) or ((sr[x] + .5f).toInt() shl 16) or ((sg[x] + .5f).toInt() shl 8) or (sb[x] + .5f).toInt() }
        return out
    }
    /** 缩成一半，宽高要是双数 */
    fun half(s: IntArray, w: Int, h: Int): IntArray = IntArray(w / 2 * (h / 2)) { i ->
        val x = i % (w / 2) * 2; val y = i / (w / 2) * 2; val a = s[y * w + x]; val b = s[y * w + x + 1]; val c = s[(y + 1) * w + x]; val d = s[(y + 1) * w + x + 1]
        fun m(q: Int) = ((a shr q and 255) + (b shr q and 255) + (c shr q and 255) + (d shr q and 255) + 2) / 4
        (0xFF shl 24) or (m(16) shl 16) or (m(8) shl 8) or m(0)
    }

    /** 通透度 0 到 100，MID 是原本的样子；往上色层变薄，往下变成雾面 */
    const val MID = 40
    private fun thinner(clear: Int) = ((clear - MID) / (100f - MID)).coerceIn(0f, 1f)
    private fun milk(clear: Int) = ((MID - clear) / MID.toFloat()).coerceIn(0f, 1f) * .7f
    /** 3.1 以前越通透模糊也越轻，更新时用来换算 */
    fun oldBlur(clear: Int) = kotlin.math.round(13 * (1 - .55f * thinner(clear))).toInt()
    /** 模糊 s dp 的时候，小图一格要多大（dp）才够细 */
    fun cell(s: Float) = (s / 2).coerceIn(1.5f, 5f)

    /** 按键用的薄玻璃 */
    fun thin(s: IntArray, dark: Boolean, clear: Int = MID): IntArray { val u = thinner(clear); val f = milk(clear); return IntArray(s.size) { i ->
        if (dark) shade(s[i], .102f, { c -> lum(c, .337f, (if (grey(c) > .337f) .75f else .4f) * (1 - .6f * u)) }, { v -> keep(v, .41f, true) }) { d -> val a = d + ((if (d <= .5f) 2 * d * .247f else 1 - 2 * (1 - d) * .753f) - d) * .6f * (1 - .6f * u); a + (.13f - a) * f }
        else shade(s[i], .02f, { it }, { v -> keep(v, .5f, false) }) { d -> val a = d + (sqrt(d) - d) * .6f * (1 - .5f * u); val b = a + (1 - a) * .4f * (1 - .7f * u); b + (.965f - b) * f }
    } }
    /** 卡片和弹窗用的厚玻璃，字比较多，所以颜色更平 */
    fun thick(s: IntArray, dark: Boolean, clear: Int = MID): IntArray { val u = thinner(clear); val f = milk(clear); return IntArray(s.size) { i ->
        if (dark) shade(s[i], .102f, { c -> lum(calm(c), .36f, .8f * (1 - .5f * u)) }, { v -> keep(v, .36f, true) }) { d -> val a = d - .953f * d * (1 - d) * .6f; a + (.14f - a) * f }
        else shade(s[i], .02f, { it }, { v -> keep(v, .62f, false) }) { d -> val a = d + (sqrt(d) - d) * .6f; val b = a + (1 - a) * .6f * (1 - .55f * u); b + (.975f - b) * f }
    } }

    /** 液态玻璃里面的颜色：不掺灰，保留壁纸原本的颜色，只在字会看不清的地方压暗或提亮。sheet 是弹窗，后面有字，压多一点 */
    fun clean(s: IntArray, dark: Boolean, clear: Int = MID, sheet: Boolean = false): IntArray {
        val m = haze(dark, clear, sheet); val lim = if (dark) (if (sheet) .24f else .36f) + .06f * thinner(clear) else (if (sheet) .72f else .58f) - .06f * thinner(clear)
        val v = FloatArray(3)
        return IntArray(s.size) { i ->
            val c = s[i]; for (q in 0..2) v[q] = (c shr (16 - 8 * q) and 255) / 255f; val y = .2126f * v[0] + .7152f * v[1] + .0722f * v[2]
            for (q in 0..2) { v[q] = (y + (v[q] - y) * 1.3f).coerceIn(0f, 1f); v[q] = if (dark) v[q] * (1 - m) else v[q] + (1 - v[q]) * m }
            val e = keep(v, lim, dark)
            // 白字要有 4.5 倍的对比，纯红纯蓝这种颜色要照真正的亮度算
            if (dark) { fun lin(x: Float): Double { return x.toDouble().pow(2.2) }; val l = 0.2126 * lin(e[0]) + 0.7152 * lin(e[1]) + 0.0722 * lin(e[2]); if (l > 0.175) { val k = (0.175 / l).pow(1 / 2.2).toFloat(); for (q in 0..2) e[q] *= k } }
            pack(e[0], e[1], e[2])
        }
    }
    /** 掺多少黑（深色）或白（浅色）；通透度越低越浓 */
    fun haze(dark: Boolean, clear: Int, sheet: Boolean = false): Float { val a = if (dark) (if (sheet) .30f else .02f) else if (sheet) .42f else .16f; return a * (1 - .8f * thinner(clear)) + (.62f - a) * milk(clear) }

    /** 扁平样式的卡片：模糊之上盖一层卡片原本的颜色，不加反光 */
    fun card(s: IntArray, dark: Boolean, sheet: Boolean = false): IntArray { val v = FloatArray(3); return IntArray(s.size) { i ->
        val c = s[i]; val k = if (dark) .70f else .72f; val to = if (dark) (if (sheet) .11f else .135f) else if (sheet) .955f else 1f; for (q in 0..2) v[q] = (c shr (16 - 8 * q) and 255) / 255f; for (q in 0..2) v[q] += (to - v[q]) * k
        val e = keep(v, if (dark) .26f else .72f, dark); pack(e[0], e[1], e[2])
    } }

    private inline fun shade(c: Int, darker: Float, whole: (FloatArray) -> FloatArray, last: (FloatArray) -> FloatArray, each: (Float) -> Float): Int {
        val v = floatArrayOf((c shr 16 and 255) / 255f - darker, (c shr 8 and 255) / 255f - darker, (c and 255) / 255f - darker); for (i in 0..2) v[i] = v[i].coerceIn(0f, 1f)
        val o = whole(v); val e = last(floatArrayOf(each(o[0]), each(o[1]), each(o[2]))); return pack(e[0], e[1], e[2])
    }
    private fun grey(c: FloatArray) = .3f * c[0] + .59f * c[1] + .11f * c[2]
    /** 字要看得清：浅色玻璃不能太暗，深色玻璃不能太亮 */
    private fun keep(c: FloatArray, lim: Float, dark: Boolean): FloatArray { val g = .2126f * c[0] + .7152f * c[1] + .0722f * c[2]; if (dark) { if (g > lim) for (i in 0..2) c[i] *= lim / g } else if (g < lim) { val k = (lim - g) / (1 - g); for (i in 0..2) c[i] += (1 - c[i]) * k }; return c }
    /** 颜色收淡一点，大块卡片上的字才不会被抢走 */
    private fun calm(c: FloatArray): FloatArray { val g = .3f * c[0] + .59f * c[1] + .11f * c[2]; return FloatArray(3) { g + (c[it] - g) * .6f } }
    /** 保留色相，亮度往 l 靠 */
    private fun lum(c: FloatArray, l: Float, k: Float): FloatArray {
        val d = l - (.3f * c[0] + .59f * c[1] + .11f * c[2]); val t = FloatArray(3) { c[it] + d }; val lo = t.min(); val hi = t.max()
        return FloatArray(3) { var v = t[it]; if (lo < 0) v = l + (v - l) * l / maxOf(l - lo, 1e-4f); if (hi > 1) v = l + (v - l) * (1 - l) / maxOf(hi - l, 1e-4f); c[it] + (v - c[it]) * k }
    }
    private fun pack(r: Float, g: Float, b: Float): Int { fun q(v: Float): Int { return (v * 255 + .5f).toInt().coerceIn(0, 255) }; return (0xFF shl 24) or (q(r) shl 16) or (q(g) shl 8) or q(b) }
}
