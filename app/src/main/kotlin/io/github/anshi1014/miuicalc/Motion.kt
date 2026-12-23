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
class Spring(var v: Float = 0f, private var k: Float = 420f) {
    var t = v
    var d = 0f
    /** 固定的阻尼；负数是跟设置里的弹性 */
    private var z = -1f
    fun to(x: Float) = apply { t = x }
    fun to(x: Float, stiff: Float, damp: Float) = apply { t = x; k = stiff; z = damp }
    fun snap(x: Float) = apply { v = x; t = x; d = 0f }
    val still get() = v == t && d == 0f
    fun step(dt: Float): Boolean {
        if (still) return false
        if (!Motion.on) { snap(t); return true }
        val kk = k * Motion.speed * Motion.speed; val c = 2 * (if (z >= 0) z else 1 - Motion.bounce) * sqrt(kk)
        val n = max(1, ceil(dt / .004f).toInt()); val h = dt / n
        repeat(n) { d += (kk * (t - v) - c * d) * h; v += d * h }
        val e = max(1e-3f, abs(t) * 1e-5f)
        if (abs(t - v) < e && abs(d) < e * 20) snap(t)
        return true
    }
}

/**
 * 拖键盘的手感，单位 dp。
 * 展开和收回：一直跟着手指走，两头再拉就只走四分之一。
 * 收起时往下拉：整块有阻力地往下移，按键不变形。
 * 动画途中按住也接得上：和当时位置的差别，会在手指走开的头一段慢慢补掉。
 */
class PadDrag {
    /** 展开程度，0 收起，1 展开 */
    var p = 0f; private set
    /** 整块往下移多少 */
    var lift = 0f; private set
    private var n0 = 0f; private var y0 = 0f; private var span = 1f; private var shut = true
    private var dp = 0f; private var dl = 0f; private var far = 0f; private var gain = 1f

    fun begin(p0: Float, l0: Float, y: Float, sp: Float) {
        y0 = y; span = sp; shut = p0 < .03f; far = 0f
        n0 = if (shut) (if (l0 > 0) -unrub(l0) / span else max(0f, p0)) else if (p0 > 1) 1 + (p0 - 1) / EDGE else p0
        dp = 0f; dl = 0f; map(n0); dp = p0 - p; dl = l0 - lift; p = p0; lift = l0
    }
    private fun map(n: Float) {
        gain = if (n > 1) EDGE else if (n < 0) (if (shut) 0f else EDGE) else 1f
        p = if (n > 1) 1 + (n - 1) * EDGE else if (n < 0) n * gain else n; lift = if (n < 0 && shut) rub(-n * span) else 0f
    }
    fun move(y: Float) { far = max(far, abs(y - y0)); map(n0 - (y - y0) / span); val k = max(0f, 1 - far / 60); p += dp * k; lift += dl * k }
    /** 手指速度 v（dp/秒，往下为正）换成展开程度的速度 */
    fun speed(v: Float) = -v / span * gain
    /** 放手后要不要展开 */
    fun opens(v: Float) = p + speed(v) * .12f > .5f
    companion object {
        private const val EDGE = .25f
        private const val L = 130f
        fun rub(x: Float): Float { val a = abs(x); val r = L * (1 - 1 / (a * .55f / L + 1)); return if (x < 0) -r else r }
        fun unrub(x: Float): Float { val a = min(abs(x), L * .95f); val r = L / .55f * (1 / (1 - a / L) - 1); return if (x < 0) -r else r }
    }
}

/** 按下去的手感，数值照 miuix 的分段按钮（按下快、放手慢、都不弹），深度取九成 */
object Press {
    const val DOWN = 1754f
    const val UP = 438f
    const val DAMP = .99f
    /** 滑块变矮多少，按键变矮多少，左右一共收进多少 dp */
    const val THUMB = .09f
    const val KEY = .072f
    const val SIDE = 3.15f
    fun wide(w: Float, p: Float) = if (w > SIDE * 4) 1 - SIDE * p / w else 1f
    fun tall(p: Float) = 1 - KEY * p
}
