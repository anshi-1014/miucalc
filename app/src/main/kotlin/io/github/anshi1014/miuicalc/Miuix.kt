package io.github.anshi1014.miuicalc

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.annotation.RequiresApi
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/*
 * miuix 的液态玻璃。折射、反光、染色和边缘亮线的算法来自 miuix-glass 和 miuix-material
 * （https://github.com/compose-miuix-ui/miuix），Copyright 2026 compose-miuix-ui contributors, Apache License 2.0。
 * 改了这些：直接从模糊好的壁纸取色，不用每一帧录背景；底色原本每个像素要取 25 次平均，这里一块只算一次；
 * 中间不折射的地方走最短的路；卡片和弹窗先把颜色调好存成一张图，中间直接贴，只算靠边的一圈；反光可以调到 200；字会看不清的地方压暗或提亮。
 */
private const val MX_SHADER = """
uniform shader bg; uniform float2 size, at, cell, tone; uniform float r, E, thick, far, ior, mirror, light, gamma, bend, glow, dark, sat, lift, under, lim, open, ta, done; uniform float3 tint; uniform float2 lamp;
const float3 LW = float3(0.2126, 0.7152, 0.0722);
float luma(float3 c) { return dot(c, LW); }
float sd(float2 c, float2 h, float r) { float2 k = abs(c) - (h - r); return length(max(k, 0.0)) - r + min(max(k.x, k.y), 0.0); }
float2 grad(float2 c, float2 h, float r) {
    float2 k = abs(c) - (h - r); float2 g = float2(c.x < 0.0 ? -1.0 : 1.0, c.y < 0.0 ? -1.0 : 1.0);
    if (k.x >= 0.0 || k.y >= 0.0) return g * normalize(max(k, 0.0) + 0.0001);
    float x = step(k.y, k.x); return g * float2(x, 1.0 - x);
}
float3 take(float2 c) { return float3(bg.eval((c + size * 0.5 + at) / cell).rgb); }
/* 边缘的弧度：0 是最外面，到 0.85 就平了。4 是 miuix 默认的弯度 */
float s5(float t) { t = clamp(0.5 + 0.5 * t, 0.0, 1.0); t = t * t * t * (t * (t * 6.0 - 15.0) + 10.0); return (t - 0.5) * 2.0; }
float slope(float x) { float t = sqrt(clamp(x, 0.000001, 1.0)); float u = 0.5 + 0.5 * t; float m = u - 1.0; float k = max(1.0 - s5(t), 0.0); return 4.0 * k * k * k * 15.0 * u * u * m * m / t; }
float fall(float3 n, float3 l, float i) {
    float dp = dot(n, l); float d = clamp(dp, -1.0, 1.0); float u = 1.0 - d; float q = sqrt(u) * (u * (u * 0.04587603 + 0.10884186) + 1.41502593);
    return max(dp, 0.0) * max(i * (1.0 - (d < 0.0 ? 3.14159265 - q : q) / 4.39822972), 0.0);
}
half4 main(float2 q) {
    float2 h = size * 0.5; float2 p = q - h; float d = min(sd(p, h, r), 0.0); float x = -d / E; float3 c; float sh = 1.0; float2 g = float2(0.0);
    if (x >= 0.85) { if (open > 0.5) return half4(0.0); c = take(p); }
    else {
        g = grad(p, h, min(r * 1.5, min(h.x, h.y))); float s = s5(sqrt(clamp(x, 0.0, 1.0))); float k = 1.0 - s; k = k * k; sh = 1.0 - k * k;
        float3 n = normalize(float3(g * slope(x), 1.0)); c = take(p + refract(float3(0.0, 0.0, -1.0), n, 1.0 / ior).xy * mix((thick - E) * 2.0, thick * 2.0, sh) * bend);
        float z = min(x / 0.33, 1.0); float rz = z >= 0.85 ? 0.0 : 1.0 - s5(sqrt(z));
        if (rz > 0.00001) {
            float3 mi = take(p + reflect(float3(0.0, 0.0, -1.0), n).xy * far * (1.0 - sh)); c = mix(c, mi, clamp(rz * mirror, 0.0, 1.0));
            c += mi * (1.0 - sh) * light * mix(0.3, 1.0, smoothstep(0.2, 1.0, distance(float3(1.0), c)));
            if (glow > 0.0) { c += glow * 0.34 * pow(1.0 - sh, 0.6) * mix(float3(1.0), mi, 0.45) * (1.0 - 0.75 * (1.0 - dark) * luma(c)); c = mix(c, float3(1.0), glow * (1.0 - dark) * 0.8 * pow(1.0 - sh, 0.45)); }
        }
    }
    /* done：底图已经调好颜色了（卡片和弹窗），这里只要折射和反光 */
    float l;
    if (done < 0.5) {
    l = clamp(luma(c), 0.0, 1.0); float v = clamp((0.5 * l + 1.0) * l * l + 1.0, 0.0, 1.0); c = mix(c, c * v / max(l, 0.01) * smoothstep(0.0, 0.1, l), 0.2);
    l = luma(c); c = mix(float3(l), c, sat) + lift; c *= mix(1.0, tone.x, under); c = mix(c, float3(tone.x), tone.y);
    float bo = 1.0 - smoothstep(0.0, 1.0, 0.5 - p.y / size.y); c = clamp(c + bo * bo * 0.04, 0.0, 1.0); if (gamma > 1.01) c = pow(c, float3(gamma));
    l = luma(c); if (dark > 0.5) { if (l > lim) c *= lim / l; } else if (l < lim) c += (1.0 - c) * (lim - l) / (1.0 - l);
    } else c = clamp(c, 0.0, 1.0);
    c = mix(c, tint, ta);
    float y = x / 0.33;
    if (y < 0.85) {
        float3 n = normalize(float3(g * min(slope(y), 1.7), 1.0)); float3 t = float3(n.x, -n.y, n.z); float w = smoothstep(0.0, 0.5, luma(c)); l = luma(c);
        float a = clamp(fall(t, float3(-0.4, 0.6, -0.8), lamp.x) + fall(t, float3(0.4, -0.6, -0.8), lamp.y) + 0.24 * clamp(length(t.xy), 0.0, 1.0), 0.0, 1.0) * mix(0.8, mix(0.2, 1.0, smoothstep(0.2, 1.0, distance(float3(1.0), c))), l);
        a = pow(a, 0.85); a = a / (a + mix(1.0, 0.7, w)); float k = mix(1.0 - l, l, w);
        c = (c + k) * (1.0 + smoothstep(0.0, 1.0, a) * mix(0.75, 0.4, w) * (1.0 + 1.1 * glow)) - k + glow * a * (0.16 + 0.5 * (1.0 - dark));
    }
    float o = open > 0.5 ? smoothstep(0.85, 0.25, x) : 1.0; return half4(half3(clamp(c, 0.0, 1.0)), 1.0) * half(o);
}
"""

/** 底色有多浓：40 是样本里的一般浓度，越通透越淡 */
private fun thin(clear: Int) = if (clear <= 40) 1.22f - .22f * clear / 40 else 1 - .88f * (clear - 40) / 60
/** 背后有多亮，换成底色的灰度和它有多浓 */
private inline fun tone(l: Float, dark: Boolean, thin: Float, more: Float, top: Float, use: (Float, Float) -> Unit) {
    val u = sqrt(l) - .5f; val cr = .8f * (l + (1 - l) * (1.587f * u * u * u + .5f)); val grey = 1 - cr + l * cr; val k = if (dark) .4f else (thin * .75f + .25f).coerceIn(0f, 1f)
    use(grey + ((if (dark) .06f else .9f) - grey) * k, (.8f * thin * cr * more).coerceIn(0f, top))
}
private fun bright(c: Int) = (.2126f * (c shr 16 and 255) + .7152f * (c shr 8 and 255) + .0722f * (c and 255)) / 255
private fun sat(dark: Boolean, sheet: Boolean) = if (sheet) 1.15f else if (dark) 1.9f else 2f
private fun limit(dark: Boolean, sheet: Boolean, big: Boolean) = if (dark) (if (sheet) .24f else if (big) .34f else .42f) else if (sheet) .74f else if (big) .6f else .5f

/** 卡片和弹窗的底图：调色和着色器里的一样，每一点的底色看它自己那一带有多亮。src 和 wide 一样大 */
fun glaze(src: IntArray, wide: IntArray, dark: Boolean, clear: Int, sheet: Boolean): IntArray {
    val t = thin(clear); val v = FloatArray(3); val sat = sat(dark, sheet); val lift = if (dark) .12f else .2f; val under = if (dark) .9f else 1f; val lim = limit(dark, sheet, true)
    return IntArray(src.size) { i ->
        val c = src[i]; for (q in 0..2) v[q] = (c shr (16 - 8 * q) and 255) / 255f
        fun lum() = .2126f * v[0] + .7152f * v[1] + .0722f * v[2]
        var l = lum(); val e = (l / .1f).coerceIn(0f, 1f); val g = .8f + .2f / max(l, .01f) * e * e * (3 - 2 * e); for (q in 0..2) v[q] *= g
        l = lum(); tone(bright(wide[i]), dark, t, if (sheet) 1.4f else 1.12f, if (sheet) .92f else 1f) { a, k -> for (q in 0..2) { var x = ((l + (v[q] - l) * sat) + lift) * (1 + (a - 1) * under); x = (x + (a - x) * k).coerceIn(0f, 1f); v[q] = if (dark) x * sqrt(x) else x } }
        l = lum(); if (dark) { if (l > lim) for (q in 0..2) v[q] *= lim / l } else if (l < lim) for (q in 0..2) v[q] += (1 - v[q]) * (lim - l) / (1 - l)
        fun p(x: Float): Int { return (x * 255 + .5f).toInt().coerceIn(0, 255) }
        (255 shl 24) or (p(v[0]) shl 16) or (p(v[1]) shl 8) or p(v[2])
    }
}

/**
 * miuix 液态玻璃的画笔。fine 给按键用，soft 是调好颜色的，给卡片和弹窗用；wide 是模糊得很开的一小张，只用来算按键的底色。
 * bend 折射 0 到 100，clear 通透度 0 到 100，shine 反光 1 到 200。
 */
@RequiresApi(33)
class Mx(fine: Bitmap, soft: Bitmap, private val wide: IntArray, private val ww: Int, private val wh: Int, private val size: IntSize, private val dark: Boolean, private val d: Float, private val bend: Int, clear: Int, private val shine: Int) {
    private val thin = thin(clear)
    private inner class Brush(b: Bitmap, big: Boolean) {
        val s = RuntimeShader(MX_SHADER).apply {
            setInputShader("bg", BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }); setFloatUniform("cell", size.width / b.width.toFloat(), size.height / b.height.toFloat())
            val e = shine / 50f; setFloatUniform("far", 200 * d); setFloatUniform("ior", 3f); setFloatUniform("mirror", .8f * e); setFloatUniform("light", e); setFloatUniform("glow", (shine / 100f - 1).coerceIn(0f, 1f)); setFloatUniform("bend", bend / 50f)
            setFloatUniform("gamma", if (dark) 1.5f else 1f); setFloatUniform("dark", if (dark) 1f else 0f); setFloatUniform("sat", sat(dark, false)); setFloatUniform("lift", if (dark) .12f else .2f); setFloatUniform("under", if (dark) .9f else 1f); setFloatUniform("lamp", if (dark) 2.4f else 1.4f, if (dark) 1.6f else .8f)
            setFloatUniform("lim", limit(dark, false, false)); setFloatUniform("done", if (big) 1f else 0f); setFloatUniform("tone", 0f, 0f)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val calm = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }; val mid = Paint(); val sx = size.width / b.width.toFloat(); val sy = size.height / b.height.toFloat()
    }
    private val key = Brush(fine, false); private val card = Brush(soft, true); private val m = android.graphics.Matrix()
    private fun lum(x: Float, y: Float) = bright(wide[(y / size.height * wh).toInt().coerceIn(0, wh - 1) * ww + (x / size.width * ww).toInt().coerceIn(0, ww - 1)])
    private fun ready(b: Brush, x: Float, y: Float, w: Float, h: Float, r: Float, open: Boolean, tint: Int, ta: Float): Float {
        val e = min(20 * d, min(w, h) / 2 * .95f); val s = b.s; s.setFloatUniform("size", w, h); s.setFloatUniform("at", x, y); s.setFloatUniform("r", r); s.setFloatUniform("E", e); s.setFloatUniform("thick", max(26.7f * d, e)); s.setFloatUniform("open", if (open) 1f else 0f)
        s.setFloatUniform("tint", (tint shr 16 and 255) / 255f, (tint shr 8 and 255) / 255f, (tint and 255) / 255f); s.setFloatUniform("ta", ta)
        if (b === key) tone(lum(x + w / 2, y + h / 2), dark, thin, 1f, 1f) { a, k -> s.setFloatUniform("tone", a, k) }
        b.paint.shader = s; return e
    }
    /** 在 (0,0) 画一块按键；左上角在壁纸的 (x, y)。tint 是按键自己的颜色，ta 是它有多浓 */
    fun draw(c: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, tint: Int = 0, ta: Float = 0f) {
        if (w < 1 || h < 1) return
        // 浅色时玻璃偏白，经典样式的深灰键要浓一点，上面的白字才清楚
        val deep = !dark && ta > .5f && (tint shr 16 and 255) * .2126f + (tint shr 8 and 255) * .7152f + (tint and 255) * .0722f < 90
        val q = min(r, min(w, h) / 2); ready(key, x, y, w, h, q, false, tint, if (deep) ta + (1 - ta) * .5f else ta); c.drawRoundRect(0f, 0f, w, h, q, q, key.paint)
    }
    /** 卡片、弹窗、图标和小按钮；open 只画一圈边 */
    fun slab(c: Canvas, x: Float, y: Float, w: Float, h: Float, r0: Float, big: Boolean, open: Boolean = false) {
        if (w < 1 || h < 1) return
        val r = min(r0, min(w, h) / 2); val b = if (big || open) card else key; val e = ready(b, x, y, w, h, r, open, 0, 0f)
        // 中间没有折射，直接贴图；圆角比边宽时，中间那块再往里收一点
        val q = ceil(e * .85f + max(0f, r - e) * .3f) + 1; val a = ceil(w - q) - 1; val z = ceil(h - q) - 1
        if (b === key || a - q < 24 * d || z - q < 24 * d) { c.drawRoundRect(0f, 0f, w, h, r, r, b.paint); return }
        fun part(l: Float, t: Float, k: Float, o: Float) { c.save(); c.clipRect(l, t, k, o); c.drawRoundRect(0f, 0f, w, h, r, r, b.paint); c.restore() }
        part(-1f, -1f, w + 1, q); part(-1f, z, w + 1, h + 1); part(-1f, q, q, z); part(a, q, w + 1, z)
        if (!open) { m.setScale(b.sx, b.sy); m.postTranslate(-x, -y); b.calm.setLocalMatrix(m); b.mid.shader = b.calm; c.drawRect(q, q, a, z, b.mid) }
    }
}
