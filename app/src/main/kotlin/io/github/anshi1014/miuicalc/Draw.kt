package io.github.anshi1014.miuicalc

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.Build
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** 字体、量字和画图元。坐标单位都是 dp，画之前先把画布放大。 */
class Pen : Measure {
    private val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dash = DashPathEffect(floatArrayOf(3f, 3f), 0f)
    private val cache = HashMap<String, Float>()
    private val p = Path()
    private var weight = 400
    private var spec = ""

    fun font(name: String, w: Int) {
        if (spec == "$name$w") return
        spec = "$name$w"; weight = w; cache.clear()
        val base = when (name) { "serif" -> Typeface.SERIF; "mono" -> Typeface.MONOSPACE; else -> Typeface.DEFAULT }
        text.typeface = if (Build.VERSION.SDK_INT >= 28) Typeface.create(base, w, false) else if (w == 300 && name == "sys") Typeface.create("sans-serif-light", 0) else if (w == 500 && name == "sys") Typeface.create("sans-serif-medium", 0) else base
    }
    override fun w(s: String) = cache.getOrPut(s) { text.textSize = 100f; text.measureText(s) / 100f }

    fun item(g: Canvas, k: K, s: String, x: Float, y: Float, w: Float, h: Float, z: Float, color: Int, alpha: Float) {
        if (alpha <= .01f) return
        val a = (alpha.coerceIn(0f, 1f) * (color ushr 24)).toInt(); val c = (color and 0xFFFFFF) or (a shl 24)
        when (k) {
            K.TEXT -> { if (z < 1) return; text.textSize = z; text.color = c; g.drawText(s, x, y, text) }
            K.BAR -> { fill.color = c; val r = min(abs(w), abs(h)) / 2; g.drawRoundRect(x, y, x + max(0f, w), y + max(0f, h), r, r, fill) }
            K.BOX -> { line.color = c; line.alpha = (a * .7f).toInt(); line.strokeWidth = 1.5f; line.pathEffect = dash; g.drawRoundRect(x, y, x + max(0f, w), y + max(0f, h), 4f, 4f, line); line.pathEffect = null }
            else -> {
                line.color = c; line.strokeWidth = max(1.5f, z * if (weight >= 500) .075f else .06f); p.rewind()
                if (k == K.RAD) {
                    val hk = z * .5f; val m = y + h
                    p.moveTo(x + hk * .06f, m - min(h * .42f, z * .42f)); p.lineTo(x + hk * .24f, m - min(h * .5f, z * .5f)); p.lineTo(x + hk * .5f, m - z * .02f); p.lineTo(x + hk * .92f, y); p.lineTo(x + w, y)
                } else {
                    val l = k == K.LP; val e = if (l) x + w * .85f else x + w * .15f; val q = if (l) x + w * .1f else x + w * .9f
                    p.moveTo(e, y); p.cubicTo(q, y + h * .28f, q, y + h * .72f, e, y + h)
                }
                g.drawPath(p, line)
            }
        }
    }
    fun draw(g: Canvas, b: Box, x: Float, y: Float, ink: Int, op: Int, alpha: Float = 1f) { for (t in b.items) item(g, t.k, t.s, t.x + x, t.y + y, t.w, t.h, t.z, if (t.op || t.k == K.BOX) op else ink, alpha) }
    fun label(g: Canvas, s: String, x: Float, y: Float, z: Float, color: Int, alpha: Float, align: Paint.Align) {
        text.textAlign = align; item(g, K.TEXT, s, x, y, 0f, 0f, z, color, alpha); text.textAlign = Paint.Align.LEFT
    }
    fun rect(g: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, color: Int, alpha: Float = 1f) { fill.color = color; fill.alpha = ((color ushr 24) * alpha.coerceIn(0f, 1f)).toInt(); g.drawRoundRect(x, y, x + w, y + h, r, r, fill) }
    /** 图标：几条折线 */
    fun icon(g: Canvas, pts: List<FloatArray>, cx: Float, cy: Float, size: Float, color: Int, alpha: Float) {
        line.color = color; line.alpha = ((color ushr 24) * alpha.coerceIn(0f, 1f)).toInt(); line.strokeWidth = size * .075f; p.rewind()
        val k = size / 24f; for (a in pts) { p.moveTo(cx + (a[0] - 12) * k, cy + (a[1] - 12) * k); for (i in 2 until a.size step 2) p.lineTo(cx + (a[i] - 12) * k, cy + (a[i + 1] - 12) * k) }
        g.drawPath(p, line)
    }
}

/** 显示区里会动的图元：旧的接着动，新的弹出来，多余的淡出。 */
class Scene {
    class Sprite(val k: K) {
        val x = Spring(); val y = Spring(); val w = Spring(); val h = Spring(); val z = Spring(); val a = Spring()
        var s = ""; var op = false; var g = 0; var dead = false
        fun step(dt: Float): Boolean { var m = x.step(dt); m = y.step(dt) || m; m = w.step(dt) || m; m = h.step(dt) || m; m = z.step(dt) || m; return a.step(dt) || m }
    }
    val m = LinkedHashMap<String, Sprite>()
    /** 不为 0 时，消失的图元往上飞这么远 */
    var fly = 0f

    fun target(list: List<Item>, pen: Measure) {
        val seen = HashSet<String>()
        for (t in list) {
            seen += t.key
            val o = m.getOrPut(t.key) {
                Sprite(t.k).apply {
                    x.v = t.x; y.v = t.y; w.v = t.w; h.v = t.h; z.v = t.z
                    if (t.k == K.TEXT) { z.v = t.z * .6f; x.v += pen.w(t.s) * t.z * .2f; y.v += t.z * .05f }
                    else if (t.k == K.BAR && t.w > t.h) { x.v += t.w / 2; w.v = 0f }
                    else { y.v += t.h * .2f; h.v = t.h * .6f }
                }
            }
            o.s = t.s; o.op = t.op || t.k == K.BOX; o.g = t.g; o.dead = false
            o.x.to(t.x); o.y.to(t.y); o.w.to(t.w); o.h.to(t.h); o.z.to(t.z); o.a.to(1f)
        }
        for ((k, o) in m) if (k !in seen && !o.dead) { o.dead = true; o.a.to(0f); o.z.to(o.z.t * .7f); if (fly != 0f) o.y.to(o.y.t - fly) else if (o.k == K.TEXT) o.x.to(o.x.t + o.z.t * .1f) }
        fly = 0f
    }
    fun step(dt: Float): Boolean { var on = false; val it = m.values.iterator(); while (it.hasNext()) { val o = it.next(); val mv = o.step(dt); on = on || mv; if (o.dead && !mv) it.remove() }; return on }
    fun draw(g: Canvas, pen: Pen, ink: Int, op: Int, a0: Float, a1: Float, y0: Float, y1: Float) { for (o in m.values) pen.item(g, o.k, o.s, o.x.v, o.y.v + if (o.g == 1) y1 else y0, o.w.v, o.h.v, o.z.v, if (o.op) op else ink, o.a.v * if (o.g == 1) a1 else a0) }
}
