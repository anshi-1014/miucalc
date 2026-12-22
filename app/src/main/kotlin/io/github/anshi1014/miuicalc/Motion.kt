package io.github.anshi1014.miuicalc

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** 全局动画参数，设置页可调 */
object Motion {
    var speed = 1f
    var bounce = .22f
    var on = true
}

/** 弹簧：随时可以改目标，位置和速度都接着走，所以动画能随时打断。 */
class Spring(var v: Float = 0f, private val k: Float = 420f) {
    var t = v
    var d = 0f
    fun to(x: Float) = apply { t = x }
    fun snap(x: Float) = apply { v = x; t = x; d = 0f }
    val still get() = v == t && d == 0f
    fun step(dt: Float): Boolean {
        if (still) return false
        if (!Motion.on) { snap(t); return true }
        val kk = k * Motion.speed * Motion.speed; val c = 2 * (1 - Motion.bounce) * sqrt(kk)
        val n = max(1, ceil(dt / .004f).toInt()); val h = dt / n
        repeat(n) { d += (kk * (t - v) - c * d) * h; v += d * h }
        val e = max(1e-3f, abs(t) * 1e-5f)
        if (abs(t - v) < e && abs(d) < e * 20) snap(t)
        return true
    }
}

/**
 * 拖键盘的手感，单位 dp。键盘只会顺着手指动：往上拉先展开，展开后再拉、或者往下拉，都是整块有阻力地移动，按键不变形。
 * p 是展开程度；raw 是手指多走的距离，往下为正。
 */
class PadDrag {
    var p = 0f; private set
    var raw = 0f; private set
    private var y = 0f
    fun begin(p0: Float, lift: Float, y0: Float) { p = p0.coerceIn(0f, 1f); raw = unrub(lift); y = y0 }
    fun move(y1: Float, span: Float) {
        var d = y1 - y; y = y1
        if (d < 0) {
            if (raw > 0) { val k = min(raw, -d); raw -= k; d += k }
            if (d < 0 && p < 1f) { val k = min((1 - p) * span, -d); p = min(1f, p + k / span); d += k; if (d > -.001f) d = 0f }
        } else if (raw < 0) { val k = min(-raw, d); raw += k; d -= k }
        raw += d
    }
    val lift get() = rub(raw)
    /** 放手后要不要展开。v 是手指速度，dp/秒，往下为正 */
    fun opens(v: Float, span: Float) = if (max(0f, raw) + v * .12f > PULL) false else p - v * .12f / span > .5f
    companion object {
        const val PULL = 60f
        private const val L = 130f
        fun rub(x: Float): Float { val a = abs(x); val r = L * (1 - 1 / (a * .55f / L + 1)); return if (x < 0) -r else r }
        fun unrub(x: Float): Float { val a = min(abs(x), L * .95f); val r = L / .55f * (1 / (1 - a / L) - 1); return if (x < 0) -r else r }
    }
}
