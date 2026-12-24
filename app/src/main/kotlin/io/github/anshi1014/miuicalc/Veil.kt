package io.github.anshi1014.miuicalc

import androidx.compose.ui.node.requireDensity
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Color as Ink
import android.graphics.ComposeShader
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.PixelCopy
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * 换样式、深浅色、壁纸和主题色时的过渡。先把旧画面拍下来盖在上面，底下马上换成新的，再让旧画面慢慢消失。
 * 所以不管画面多复杂，动的时候都只是画一张图，不会卡。
 */
class Veil {
    enum class Kind { LAYERS, SPREAD }      // 先背景后按键；从点的地方散开
    private class Part(val box: RectF, val r: Float)
    private var old by mutableStateOf<Bitmap?>(null); private var p by mutableFloatStateOf(0f)
    var on by mutableStateOf(false); private set
    /** 手指最后点在哪里，散开时从这里开始 */
    var at = Offset.Zero
    val spots = ArrayList<SpotNode>()
    private var kind = Kind.LAYERS; private var from = Offset.Zero; private var parts = emptyList<Part>(); private var run = 0; private var taking = false; private var soft: Shader? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private val hole = Path()

    fun shift(scope: CoroutineScope, a: Activity?, size: IntSize, how: Kind, deck: Int, apply: () -> Unit) {
        if (a == null || !Motion.on || Build.VERSION.SDK_INT < 26 || size.width < 1 || size.height < 1 || taking) { apply(); return }
        taking = true
        scope.launch {
            val shot = try { grab(a, size) } finally { taking = false }
            if (shot == null) { apply(); return@launch }
            val id = ++run; val last = old
            parts = if (how == Kind.LAYERS) spots.mapNotNull { if (it.deck == deck) it.part(size)?.let { (b, r) -> Part(b, r) } else null }.sortedBy { it.box.top } else emptyList()
            soft = BitmapShader(shot, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); kind = how; from = at; p = 0f; old = shot; on = true
            apply()
            try {
                // 换成新样式的那一帧要重算玻璃，比较久；等它画出来才开始计时
                withFrameNanos {}; withFrameNanos {}; last?.recycle(); val t0 = withFrameNanos { it }; val long = LENGTH / Motion.speed.coerceAtLeast(.2f)
                while (id == run && p < 1f) withFrameNanos { p = ((it - t0) / 1e6f / long).coerceIn(0f, 1f) }
            } finally { if (id == run) { old = null; on = false; soft = null; parts = emptyList() } }
        }
    }

    fun draw(d: DrawScope) {
        val b = old ?: return; val s = soft ?: return; val c = d.drawContext.canvas.nativeCanvas; val w = b.width.toFloat(); val h = b.height.toFloat(); val t = p; paint.shader = s
        if (kind == Kind.SPREAD) {
            val far = hypot(max(from.x, w - from.x), max(from.y, h - from.y)); val edge = w * .58f; val r = ease(t) * (far + edge); if (r < 1f) { paint.alpha = 255; c.drawRect(0f, 0f, w, h, paint); return }
            val a = max(0f, (r - edge) / r); val n = 8; val stops = FloatArray(n + 1) { a + (1 - a) * it / n }; val inks = IntArray(n + 1) { Ink.argb((ease((r * stops[it] - (r - edge)) / edge) * 255).toInt().coerceIn(0, 255), 0, 0, 0) }
            paint.shader = ComposeShader(s, RadialGradient(from.x, from.y, r, inks, stops, Shader.TileMode.CLAMP), PorterDuff.Mode.DST_IN); paint.alpha = 255; c.drawRect(0f, 0f, w, h, paint); return
        }
        if (parts.isEmpty()) { paint.alpha = ((1 - ease(t)) * 255).toInt(); c.drawRect(0f, 0f, w, h, paint); return }
        val back = 1 - ease(t / .62f)
        if (back > 0) { hole.rewind(); hole.fillType = Path.FillType.EVEN_ODD; hole.addRect(0f, 0f, w, h, Path.Direction.CW); for (x in parts) hole.addRoundRect(x.box, x.r, x.r, Path.Direction.CW); paint.alpha = (back * 255).toInt(); c.drawPath(hole, paint) }
        val lo = parts.first().box.top; val run = max(1f, parts.last().box.top - lo)
        for (x in parts) { val k = 1 - ease((t - .22f - .3f * (x.box.top - lo) / run) / .48f); if (k > 0) { paint.alpha = (k * 255).toInt(); c.drawRoundRect(x.box, x.r, x.r, paint) } }
    }
    private fun ease(t: Float) = if (t <= 0) 0f else if (t >= 1) 1f else .5f - cos(PI.toFloat() * t) / 2

    private suspend fun grab(a: Activity, size: IntSize): Bitmap? {
        val b = try { Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888) } catch (_: OutOfMemoryError) { return null }
        return withTimeoutOrNull(150) { suspendCancellableCoroutine { c ->
            try { PixelCopy.request(a.window, b, { r -> if (c.isActive) c.resume(b.takeIf { r == PixelCopy.SUCCESS }) }, android.os.Handler(android.os.Looper.getMainLooper())) }
            catch (_: IllegalArgumentException) { if (c.isActive) c.resume(null) }
        } }
    }
    companion object { const val LENGTH = 750f }
}
val LocalVeil = staticCompositionLocalOf<Veil?> { null }
/** 现在画的是哪一层画面：0 计算，1 换算首页，2 工具，3 设置，4 壁纸 */
val LocalDeck = staticCompositionLocalOf { 0 }

@Composable
fun VeilView(v: Veil) { if (v.on) Spacer(Modifier.fillMaxSize().drawBehind { v.draw(this) }) }

/** 记下这一块在哪里，过渡时背景先变，它后变 */
@Composable
fun Modifier.spot(r: Dp = 0.dp, pct: Int = -1, live: () -> Boolean = { true }): Modifier { val v = LocalVeil.current; return if (v == null) this else this then SpotElement(v, LocalDeck.current, r, pct, live) }
private class SpotElement(val v: Veil, val deck: Int, val r: Dp, val pct: Int, val live: () -> Boolean) : ModifierNodeElement<SpotNode>() {
    override fun create() = SpotNode(v, deck, r, pct, live)
    override fun update(node: SpotNode) { node.deck = deck; node.r = r; node.pct = pct; node.live = live }
    override fun equals(other: Any?) = other is SpotElement && other.v === v && other.deck == deck && other.r == r && other.pct == pct && other.live === live
    override fun hashCode() = 31 * (31 * deck + r.hashCode()) + pct
    override fun InspectorInfo.inspectableProperties() { name = "spot" }
}
class SpotNode(private val v: Veil, var deck: Int, var r: Dp, var pct: Int, var live: () -> Boolean) : Modifier.Node(), GlobalPositionAwareModifierNode {
    private var me: LayoutCoordinates? = null
    override fun onAttach() { v.spots.add(this) }
    override fun onDetach() { v.spots.remove(this); me = null }
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { me = coordinates }
    fun part(size: IntSize): Pair<RectF, Float>? {
        val c = me?.takeIf { it.isAttached } ?: return null; if (!live()) return null; val b = c.boundsInWindow(); if (b.width < 8 || b.height < 8 || b.right < 1 || b.bottom < 1 || b.left > size.width - 1 || b.top > size.height - 1) return null
        val d = c.size.width.toFloat().coerceAtLeast(1f); val k = b.width / d; val m = min(b.width, b.height) / 2
        return RectF(b.left, b.top, b.right, b.bottom) to min(m, if (pct >= 0) m * pct / 100f else r.value * requireDensity().density * k.coerceAtMost(1f))
    }
}
