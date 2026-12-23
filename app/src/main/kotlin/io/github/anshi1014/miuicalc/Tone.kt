package io.github.anshi1014.miuicalc

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** 从壁纸里挑一个主题色 */
object Tone {
    /** 预设壁纸配好的颜色。光斑和纯色本来就跟着主题色，所以没有 */
    val built = mapOf("ocean" to 0xFF2A86D8.toInt(), "mint" to 0xFF12996F.toInt(), "violet" to 0xFF8457F0.toInt(), "sunset" to 0xFFE0607A.toInt(), "mono" to 0xFF6B7280.toInt())

    fun light(c: Int): Float { fun q(s: Int): Float { val v = (c shr s and 255) / 255f; return if (v <= .04045f) v / 12.92f else ((v + .055f) / 1.055f).pow(2.4f) }; return .2126f * q(16) + .7152f * q(8) + .0722f * q(0) }

    /** 找画面里最多、最鲜艳的色相。几乎没有颜色的照片返回 null */
    fun pick(px: IntArray): Int? {
        val sum = FloatArray(BINS); val rs = FloatArray(BINS); val gs = FloatArray(BINS); val bs = FloatArray(BINS); var all = 0f
        for (c in px) {
            val r = (c shr 16 and 255) / 255f; val g = (c shr 8 and 255) / 255f; val b = (c and 255) / 255f; val hi = max(r, max(g, b)); val lo = min(r, min(g, b)); val d = hi - lo
            if (hi < .16f || d < .07f || d / hi < .16f) continue
            val h = (if (hi == r) (g - b) / d + 6 else if (hi == g) (b - r) / d + 2 else (r - g) / d + 4) % 6; val i = (h / 6 * BINS).toInt().coerceIn(0, BINS - 1); val w = d * d / hi
            sum[i] += w; rs[i] += r * w; gs[i] += g * w; bs[i] += b * w; all += w
        }
        if (px.isEmpty() || all / px.size < .004f) return null
        fun near(a: FloatArray, i: Int) = a[(i + BINS - 1) % BINS] * .7f + a[i] + a[(i + 1) % BINS] * .7f
        val i = (0 until BINS).maxByOrNull { near(sum, it) }!!; val w = near(sum, i); return readable(near(rs, i) / w, near(gs, i) / w, near(bs, i) / w)
    }

    /** 提高鲜艳度，再把亮度调到浅色和深色底上都看得清 */
    fun readable(r: Float, g: Float, b: Float): Int {
        val hi = max(r, max(g, b)); val lo = min(r, min(g, b)); val d = max(hi - lo, 1e-4f); val s = (d / max(hi, 1e-4f)).coerceIn(.62f, .88f)
        val v = floatArrayOf(r, g, b); for (i in 0..2) v[i] = 1 - s * (hi - v[i]) / d
        fun pack(k: Float, w: Float): Int { fun q(x: Float): Int { return ((x * k + (1 - x * k) * w) * 255 + .5f).toInt().coerceIn(0, 255) }; return (0xFF shl 24) or (q(v[0]) shl 16) or (q(v[1]) shl 8) or q(v[2]) }
        if (light(pack(1f, 0f)) < DARK) { var w = 0f; while (w < .9f && light(pack(1f, w)) < DARK) w += .02f; return pack(1f, w) }
        var k = 1f; while (k > .1f && light(pack(k, 0f)) > LIGHT) k -= .02f; return pack(k, 0f)
    }
    private const val BINS = 24
    const val DARK = .165f
    const val LIGHT = .29f
}
