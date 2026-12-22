package io.github.anshi1014.miuicalc

import kotlin.math.ceil
import kotlin.math.exp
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
        val mid = FloatArray(w * h * 3); val out = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            var r = 0f; var g = 0f; var b = 0f
            for (i in -n..n) { val c = src[y * w + (x + i).coerceIn(0, w - 1)]; val q = k[i + n]; r += (c shr 16 and 255) * q; g += (c shr 8 and 255) * q; b += (c and 255) * q }
            val o = (y * w + x) * 3; mid[o] = r; mid[o + 1] = g; mid[o + 2] = b
        }
        for (y in 0 until h) for (x in 0 until w) {
            var r = 0f; var g = 0f; var b = 0f
            for (i in -n..n) { val o = ((y + i).coerceIn(0, h - 1) * w + x) * 3; val q = k[i + n]; r += mid[o] * q; g += mid[o + 1] * q; b += mid[o + 2] * q }
            out[y * w + x] = pack(r / 255, g / 255, b / 255)
        }
        return out
    }
    /** 缩成一半，宽高要是双数 */
    fun half(s: IntArray, w: Int, h: Int): IntArray = IntArray(w / 2 * (h / 2)) { i ->
        val x = i % (w / 2) * 2; val y = i / (w / 2) * 2; val a = s[y * w + x]; val b = s[y * w + x + 1]; val c = s[(y + 1) * w + x]; val d = s[(y + 1) * w + x + 1]
        fun m(q: Int) = ((a shr q and 255) + (b shr q and 255) + (c shr q and 255) + (d shr q and 255) + 2) / 4
        (0xFF shl 24) or (m(16) shl 16) or (m(8) shl 8) or m(0)
    }

    /** 按键用的薄玻璃 */
    fun thin(s: IntArray, dark: Boolean) = IntArray(s.size) { i ->
        if (dark) shade(s[i], .102f, { c -> lum(c, .337f, if (.3f * c[0] + .59f * c[1] + .11f * c[2] > .337f) .75f else .4f) }) { d -> d + ((if (d <= .5f) 2 * d * .247f else 1 - 2 * (1 - d) * .753f) - d) * .6f }
        else shade(s[i], .02f, { it }) { d -> val a = d + (sqrt(d) - d) * .6f; a + (1 - a) * .4f }
    }
    /** 卡片和弹窗用的厚玻璃，字比较多，所以颜色更平 */
    fun thick(s: IntArray, dark: Boolean) = IntArray(s.size) { i ->
        if (dark) shade(s[i], .102f, { c -> lum(calm(c), .36f, .8f) }) { d -> d - .953f * d * (1 - d) * .6f }
        else shade(s[i], .02f, { it }) { d -> val a = d + (sqrt(d) - d) * .6f; a + (1 - a) * .6f }
    }

    private inline fun shade(c: Int, darker: Float, whole: (FloatArray) -> FloatArray, each: (Float) -> Float): Int {
        val v = floatArrayOf((c shr 16 and 255) / 255f - darker, (c shr 8 and 255) / 255f - darker, (c and 255) / 255f - darker); for (i in 0..2) v[i] = v[i].coerceIn(0f, 1f)
        val o = whole(v); return pack(each(o[0]), each(o[1]), each(o[2]))
    }
    /** 颜色收淡一点，大块卡片上的字才不会被抢走 */
    private fun calm(c: FloatArray): FloatArray { val g = .3f * c[0] + .59f * c[1] + .11f * c[2]; return FloatArray(3) { g + (c[it] - g) * .6f } }
    /** 保留色相，亮度往 l 靠 */
    private fun lum(c: FloatArray, l: Float, k: Float): FloatArray {
        val d = l - (.3f * c[0] + .59f * c[1] + .11f * c[2]); val t = FloatArray(3) { c[it] + d }; val lo = t.min(); val hi = t.max()
        return FloatArray(3) { var v = t[it]; if (lo < 0) v = l + (v - l) * l / maxOf(l - lo, 1e-4f); if (hi > 1) v = l + (v - l) * (1 - l) / maxOf(hi - l, 1e-4f); c[it] + (v - c[it]) * k }
    }
    private fun pack(r: Float, g: Float, b: Float): Int { fun q(v: Float): Int { return (v * 255 + .5f).toInt().coerceIn(0, 255) }; return (0xFF shl 24) or (q(r) shl 16) or (q(g) shl 8) or q(b) }
}
