package io.github.anshi1014.miuicalc

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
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
