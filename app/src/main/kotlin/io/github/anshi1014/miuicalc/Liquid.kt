package io.github.anshi1014.miuicalc

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tanh

/** 液态玻璃要用着色器，Android 13 才有 */
val canLiquid = Build.VERSION.SDK_INT >= 33
/** 现在有没有开着液态玻璃 */
val Look.wet get() = canLiquid && isGlass && liquid

/*
 * 折射的算法来自 AndroidLiquidGlass（https://github.com/Kyant0/AndroidLiquidGlass）。
 * Copyright 2025 Kyant, Apache License 2.0。这里改成直接从模糊好的壁纸取色，不用每一帧重新截取和模糊背景。
 */
private const val SHAPE = """
float sd(float2 c, float2 h, float r) { float2 k = abs(c) - (h - r); return length(max(k, 0.0)) - r + min(max(k.x, k.y), 0.0); }
float2 grad(float2 c, float2 h, float r) {
    float2 k = abs(c) - (h - r); float2 g = float2(c.x < 0.0 ? -1.0 : 1.0, c.y < 0.0 ? -1.0 : 1.0);
    if (k.x >= 0.0 || k.y >= 0.0) return g * normalize(max(k, 0.0) + 0.0001);
    float x = step(k.y, k.x); return g * float2(x, 1.0 - x);
}
/* 离边缘越近弯得越多 */
float2 bend(float2 p, float2 h, float r, float d, float2 g, float H, float A) { float m = min(d, 0.0); if (H <= 0.0 || -m >= H) return p; float x = 1.0 + m / H; return p - g * (1.0 - sqrt(max(0.0, 1.0 - x * x))) * A; }
/* 边线和里面的反光，光从左上来 */
half3 shine(half3 c, float d, float2 g, float u, float H, float dark) {
    float n = dot(g, float2(0.7071)); float w = abs(n); float e = 1.0 - smoothstep(0.0, 1.25 * u, abs(d + 0.55 * u));
    c += half3(e * mix(0.62, 0.5, dark) * w); c -= half3(0.06 * smoothstep(-5.0 * u, 0.0, d) * (1.0 - w) * (1.0 - dark));
    return c + half3(0.12 * smoothstep(-0.8 * H - u, 0.0, d) * max(0.0, -n) * (1.0 - dark * 0.4));
}
"""
private const val KEY_SHADER = """
uniform shader bg; uniform float2 size, at, cell, tip; uniform float r, H, A, u, dark, press; uniform float4 fill;
$SHAPE
half4 main(float2 q) {
    float2 h = size * 0.5; float2 p = q - h; float d = sd(p, h, r); float2 g = grad(p, h, min(r * 1.5, min(h.x, h.y)));
    float2 o = bend(p, h, r, d, g, H, A); half3 c = bg.eval((o + h + at) / cell).rgb;
    half y = dot(c, half3(0.213, 0.715, 0.072)); c = clamp(mix(half3(y), c, half(1.4)), 0.0, 1.0); c = mix(c, half3(fill.rgb), half(fill.a));
    if (press > 0.0) { float s = min(size.x, size.y); c += half3(press * (0.03 + 0.13 * (1.0 - smoothstep(s * 0.3, s * 1.4, distance(q, tip))))); }
    return half4(clamp(shine(c, d, g, u, H, dark), 0.0, 1.0), 1.0);
}
"""
/* 卡片、弹窗、图标和小按钮：中间照旧是磨砂，字才看得清；靠边的一圈换成折射。open 是中间镂空，只留一圈 */
private const val SLAB_SHADER = """
uniform shader bg, body; uniform float2 size, at, cell, wide; uniform float r, H, A, u, dark, open; uniform float4 fill;
$SHAPE
half4 main(float2 q) {
    float2 h = size * 0.5; float2 p = q - h; float d = sd(p, h, r); half3 b = body.eval((q + at) / wide).rgb;
    if (-d >= H) return open > 0.5 ? half4(0.0) : half4(b, 1.0);
    float2 g = grad(p, h, min(r * 1.5, min(h.x, h.y))); half3 c = bg.eval((bend(p, h, r, d, g, H, A) + h + at) / cell).rgb;
    half y = dot(c, half3(0.213, 0.715, 0.072)); c = clamp(mix(half3(y), c, half(1.4)), 0.0, 1.0); c = mix(c, half3(fill.rgb), half(fill.a));
    float k = smoothstep(-H, -0.2 * H, d); c = shine(open > 0.5 ? c : mix(b, c, half(k)), d, g, u, H, dark); half a = half(open > 0.5 ? k : 1.0);
    return half4(clamp(c, 0.0, 1.0), 1.0) * a;
}
"""
private const val DROP_SHADER = """
uniform shader content; uniform float2 size; uniform float r, H, A, u, dark, on;
$SHAPE
half4 main(float2 q) {
    float2 h = size * 0.5; float2 p = q - h; float d = sd(p, h, r); float a = clamp(0.5 - d, 0.0, 1.0); if (a <= 0.0) return half4(0.0);
    float2 g = grad(p, h, min(r * 1.5, min(h.x, h.y))); half4 c = content.eval(bend(p, h, r, d, g, H, A) + h);
    return half4(clamp(mix(c.rgb, shine(c.rgb, d, g, u, max(H, 0.01), dark), half(on)), 0.0, 1.0), 1.0) * half(a);
}
"""

/** 液态玻璃的按键：从模糊好的壁纸取色，只算边缘怎么弯。bend 是设置里的折射强度，50 是折射 20、边缘 20 */
@RequiresApi(33)
class Wet(b: Bitmap, thin: Bitmap, thick: Bitmap, private val size: IntSize, private val dark: Boolean, val d: Float, bend: Int, clear: Int, private val haze: Float) {
    private val cx = size.width / b.width.toFloat(); private val cy = size.height / b.height.toFloat()
    private val source = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }
    private val shader = RuntimeShader(KEY_SHADER).apply { setInputShader("bg", source); setFloatUniform("cell", cx, cy); setFloatUniform("u", d); setFloatUniform("dark", if (dark) 1f else 0f) }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).also { it.shader = shader }
    private val plain = Paint(Paint.FILTER_BITMAP_FLAG); private val pic = b; private val box = android.graphics.RectF()
    val amount = amount(bend) * d; val rim = rim(bend) * d
    private val base = veil(clear)
    private inner class Slab(t: Bitmap) {
        private val s = RuntimeShader(SLAB_SHADER).apply {
            setInputShader("bg", source); setInputShader("body", BitmapShader(t, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }); setFloatUniform("cell", cx, cy); setFloatUniform("wide", size.width / t.width.toFloat(), size.height / t.height.toFloat())
            setFloatUniform("u", d); setFloatUniform("dark", if (dark) 1f else 0f); val v = if (dark) 0f else 1f; setFloatUniform("fill", v, v, v, haze)
        }
        private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val calm = BitmapShader(t, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }; private val m = android.graphics.Matrix(); private val mid = Paint(); private val tx = size.width / t.width.toFloat(); private val ty = size.height / t.height.toFloat()
        fun draw(c: android.graphics.Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, open: Boolean) {
            val e = min(min(rim, 16 * d), min(w, h) * .32f); s.setFloatUniform("size", w, h); s.setFloatUniform("at", x, y); s.setFloatUniform("r", r); s.setFloatUniform("H", e); s.setFloatUniform("A", min(amount, min(w, h) * .6f)); s.setFloatUniform("open", if (open) 1f else 0f)
            p.shader = s
            // 中间没有折射，直接贴图就好；只有靠边的一圈才要算。圆角比边宽时，中间那块再往里收一点
            val q = ceil(e + max(0f, r - e) * .3f) + 1; val a = ceil(w - q) - 1; val z = ceil(h - q) - 1
            if (a - q < 24 * d || z - q < 24 * d) { c.drawRoundRect(0f, 0f, w, h, r, r, p); return }
            fun part(l: Float, t: Float, b: Float, o: Float) { c.save(); c.clipRect(l, t, b, o); c.drawRoundRect(0f, 0f, w, h, r, r, p); c.restore() }
            part(-1f, -1f, w + 1, q); part(-1f, z, w + 1, h + 1); part(-1f, q, q, z); part(a, q, w + 1, z)
            if (!open) { m.setScale(tx, ty); m.postTranslate(-x, -y); calm.setLocalMatrix(m); mid.shader = calm; c.drawRect(q, q, a, z, mid) }
        }
    }
    private val light by lazy { Slab(thin) }; private val heavy by lazy { Slab(thick) }
    /** 卡片这一类：big 是卡片和弹窗，字比较多，中间磨砂比较厚；open 只画一圈边 */
    fun slab(c: android.graphics.Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, big: Boolean, open: Boolean = false) { if (w >= 1 && h >= 1) (if (big) heavy else light).draw(c, x, y, w, h, min(r, min(w, h) / 2), open) }

    /** 在 (0,0) 画一块；左上角在壁纸的 (x, y)。tint 是按键自己的颜色，ta 是它有多浓；p 是按下多少，(tx, ty) 是手指的位置 */
    fun draw(c: android.graphics.Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, tint: Int = 0, ta: Float = 0f, p: Float = 0f, tx: Float = 0f, ty: Float = 0f) {
        if (w < 1 || h < 1) return
        shader.setFloatUniform("size", w, h); shader.setFloatUniform("at", x, y); shader.setFloatUniform("r", min(r, min(w, h) / 2)); shader.setFloatUniform("H", min(rim, min(w, h) / 2)); shader.setFloatUniform("A", min(amount, min(w, h) * .6f) * (1 + .25f * p)); shader.setFloatUniform("press", p.coerceIn(0f, 1.2f)); shader.setFloatUniform("tip", tx, ty)
        val t = if (ta > 0) tint else if (dark) 0xFF1A1A1F.toInt() else -1; shader.setFloatUniform("fill", (t shr 16 and 255) / 255f, (t shr 8 and 255) / 255f, (t and 255) / 255f, if (ta > 0) max(ta, base) else base)
        paint.shader = shader; c.drawRoundRect(0f, 0f, w, h, min(r, min(w, h) / 2), min(r, min(w, h) / 2), paint)
    }
    /** 不弯的底，给水滴滑块当背景 */
    fun flat(c: android.graphics.Canvas, x: Float, y: Float) { box.set(-x, -y, size.width - x, size.height - y); c.drawBitmap(pic, null, box, plain) }
    companion object {
        fun amount(bend: Int) = 20f * bend / 50
        fun rim(bend: Int) = 10 + 10f * bend / 50
        /** 通透度换成底色有多浓：40 是三成，越通透越淡 */
        fun veil(clear: Int) = if (clear <= Frost.MID) .7f - .4f * clear / Frost.MID else .3f * (100 - clear) / (100 - Frost.MID)
    }
}

/** 一颗能变液态的按键：颜色、按下多少、手指在哪里 */
class Live(val sink: State<Float>) { var tint = 0; var ta = 0f; var x by mutableFloatStateOf(0f); var y by mutableFloatStateOf(0f) }

/** 按下去鼓起来多少倍 */
fun swell(hDp: Float, p: Float) = 1 + 7f / max(30f, hDp) * p
/** 按住拖的时候，按键被手指拉过去一点点，越远越拉不动 */
fun tug(v: Float, s: Float) = s * tanh(.05f * v / s)

/**
 * 分段按钮的滑块。平常照旧画；液态玻璃时按住或滑动就变成一滴水，放大一点，把底下的字弯进来。
 * box 是滑块的位置，back 画轨道，thumb 画平常的滑块（传进来的是还剩多少），under 画轨道下面的东西，fill 是滑块平常的颜色。
 * 没有淡入淡出：水滴从滑块原来的大小、圆角和颜色开始，慢慢变大、变透明、开始折射，松手原路回去。
 */
@Composable
fun Modifier.droplet(p: () -> Float, box: DrawScope.() -> Rect, back: DrawScope.() -> Unit, thumb: DrawScope.(Float) -> Unit, under: DrawScope.(Page, Float, Float) -> Unit, fill: Color, keep: Float = 0f, grow: Float = .3f): Modifier {
    val page = LocalPage.current; val wet = page?.kit?.wet
    if (!canLiquid || page == null || wet == null) return drawBehind { back(this); thumb(this, 1f) }
    return wetDrop(page, wet, p, box, back, thumb, under, fill, keep, grow)
}
@RequiresApi(33)
@Composable
private fun Modifier.wetDrop(page: Page, wet: Wet, p: () -> Float, box: DrawScope.() -> Rect, back: DrawScope.() -> Unit, thumb: DrawScope.(Float) -> Unit, under: DrawScope.(Page, Float, Float) -> Unit, fill: Color, keep: Float, grow: Float): Modifier {
    val words = rememberGraphicsLayer(); val drop = rememberGraphicsLayer(); val shader = remember { RuntimeShader(DROP_SHADER) }; val me = remember { arrayOfNulls<LayoutCoordinates>(1) }; val dark = page.kit?.dark == true
    return this.onGloballyPositioned { me[0] = it }.drawWithContent {
        val q = p(); val a = q.coerceIn(0f, 1f); back(this); thumb(this, 1 - a); if (a < .01f) { drawContent(); return@drawWithContent }
        shot(words) { this@drawWithContent.drawContent() }; drawLayer(words)
        val t = box(this); val w = t.width + min(t.width * grow, 20.dp.toPx()) * q; val h = t.height * (1 + grow * q); val l = t.center.x - w / 2; val o = t.center.y - h / 2; val r = min(h / 2, 8.dp.toPx() + (h / 2 - 8.dp.toPx()) * a.coerceAtLeast(if (t.height < 31.dp.toPx()) 1f else 0f))
        val at = page.where(me[0]); val whole = size
        shot(drop, IntSize(ceil(w).toInt(), ceil(h).toInt())) { inset(-l, -o, size.width + l - whole.width, size.height + o - whole.height) { wet.flat(drawContext.canvas.nativeCanvas, at.x, at.y); under(this, page, at.x, at.y); back(this); drawRect(fill.copy(alpha = fill.alpha * (1 - (1 - keep) * a)), Offset(l, o), Size(w, h)); drawLayer(words) } }
        shader.setFloatUniform("size", w, h); shader.setFloatUniform("r", r); shader.setFloatUniform("H", min(11.dp.toPx(), h / 2) * a); shader.setFloatUniform("A", min(15.dp.toPx(), wet.amount) * a); shader.setFloatUniform("u", density); shader.setFloatUniform("dark", if (dark) 1f else 0f); shader.setFloatUniform("on", a)
        drop.renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        translate(l, o) { drawLayer(drop) }
    }
}

/**
 * 可以滑动的内容碰到底下的键盘时，不直接切断：最后一小段慢慢模糊、淡出。
 * left 是下面还有多少没露出来（像素），滑到底就完全清楚。
 */
@Composable
fun Modifier.seam(left: () -> Int): Modifier {
    val all = rememberGraphicsLayer(); val small = rememberGraphicsLayer(); val blurs = Build.VERSION.SDK_INT >= 31
    return drawWithContent {
        val k = (left() / 28.dp.toPx()).coerceIn(0f, 1f); if (k <= 0f) { drawContent(); return@drawWithContent }
        shot(all) { this@drawWithContent.drawContent() }; val b = min(52.dp.toPx(), size.height * .4f); val top = size.height - b; val rest = Color.Black.copy(alpha = 1 - k)
        // 清楚的那一份：到了衔接处的一半就淡掉
        masked(Brush.verticalGradient(0f to Color.Black, (if (blurs) .62f else 1f) to rest, 1f to rest, startY = top, endY = size.height)) { drawLayer(all) }
        if (blurs) soft(all, small, b, top, k)
    }
}
@RequiresApi(31)
private fun ContentDrawScope.soft(all: androidx.compose.ui.graphics.layer.GraphicsLayer, small: androidx.compose.ui.graphics.layer.GraphicsLayer, b: Float, top: Float, k: Float) {
    val n = 3f; val r = 7.dp.toPx() / n; val m = 20.dp.toPx(); val area = Size(size.width + 2 * m, b + 2 * m)
    small.renderEffect = BlurEffect(r, r, TileMode.Decal); shot(small, IntSize(ceil(area.width / n).toInt(), ceil(area.height / n).toInt())) { scale(1 / n, Offset.Zero) { translate(m, m - top) { drawLayer(all) } } }
    masked(Brush.verticalGradient(0f to Color.Transparent, .45f to Color.Black.copy(alpha = k), 1f to Color.Transparent, startY = top, endY = size.height)) { translate(-m, top - m) { scale(n, Offset.Zero) { drawLayer(small) } } }
}
/** 画完再乘上一张渐变的蒙版 */
private inline fun DrawScope.masked(mask: Brush, crossinline block: DrawScope.() -> Unit) {
    drawIntoCanvas { c -> c.saveLayer(Rect(0f, 0f, size.width, size.height), androidx.compose.ui.graphics.Paint()); c.clipRect(0f, 0f, size.width, size.height); block(this); drawRect(mask, blendMode = BlendMode.DstIn); c.restore() }
}

/**
 * 把一段画面存进图层。密度要先抄成固定的数字再交给图层：直接交出去的是「正在画的这个范围」，
 * 图层套图层时两边会互相问密度，问到堆栈溢出。
 * 画的时候要把外面这一层的画布换成图层的，不然 drawContent 会直接画到屏幕上，图层里是空的。
 */
fun DrawScope.shot(to: androidx.compose.ui.graphics.layer.GraphicsLayer, area: IntSize = IntSize(ceil(size.width).toInt(), ceil(size.height).toInt()), block: DrawScope.() -> Unit) {
    val host = this
    to.record(androidx.compose.ui.unit.Density(density, fontScale), layoutDirection, area) { host.draw(drawContext.density, drawContext.layoutDirection, drawContext.canvas, drawContext.size, drawContext.graphicsLayer, block) }
}
