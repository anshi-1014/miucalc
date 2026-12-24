package io.github.anshi1014.miuicalc

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Color as Ink
import android.graphics.ComposeShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * 换样式、深浅色、壁纸和主题色时的过渡。先把旧画面拍下来盖在上面，底下马上换成新的，再让旧画面慢慢消失。
 * 还没走完又换一次，就再盖一层，几层各走各的，不用等，也不会停住。
 * 手指正在动的滑块和开关不用照片，用旧的颜色继续画，所以一直跟手。
 */
class Veil {
    enum class Kind { LAYERS, SPREAD }      // 先背景后按键；从点的地方散开
    private class Part(val node: SpotNode, val pos: Offset, val box: RectF, val r: Float)
    private class Old(val node: GhostNode, val draw: DrawScope.(Offset) -> Unit)
    private class Layer(shot: Bitmap, val kind: Kind, val from: Offset, val parts: List<Part>, val olds: List<Old>) {
        var p by mutableFloatStateOf(0f); var fast = false; val live = LinkedHashSet<Old>(); val soft = BitmapShader(shot, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        fun watch() { for (o in olds) if (o.node.moving()) live.add(o) }
    }
    private class Piece(val box: RectF, val r: Float, val dx: Float, val dy: Float) { var a = 1f }

    /** 从旧到新；旧的盖在最上面 */
    private val layers = mutableStateListOf<Layer>()
    val on: Boolean get() = layers.isNotEmpty()
    /** 手指最后点在哪里，散开时从这里开始 */
    var at = Offset.Zero
    val spots = ArrayList<SpotNode>(); val ghosts = ArrayList<GhostNode>()
    /** 过渡途中又要拍照时，用它拍底下的画面，不会拍到还没走完的那几层 */
    var sheet: GraphicsLayer? = null; var want by mutableStateOf(false); private set
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private val mask = Paint().also { it.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }; private val veilPaint = Paint(); private val m = Matrix()

    /** 拍好照就换（apply），然后开始过渡。换之前都可以取消，取消了就当没有这一次 */
    suspend fun shift(scope: CoroutineScope, a: Activity?, size: IntSize, how: Kind, from: Offset, deck: Int, apply: () -> Unit) {
        if (a == null || !can || size.width < 1 || size.height < 1) { apply(); return }
        val clean = if (on) copy() else null; val shot = clean ?: grab(a, size); currentCoroutineContext().ensureActive(); if (shot == null) { apply(); return }
        if (clean == null) layers.clear()
        val x = Layer(shot, how, from, spots.mapNotNull { if (it.deck == deck) it.now(size)?.let { n -> Part(it, n.pos, n.box, n.r) } else null }.sortedBy { it.box.top }, ghosts.filter { it.deck == deck }.map { Old(it, it.draw) }); x.watch()
        if (layers.size >= 3) layers.first().fast = true; while (layers.size >= 5) layers.removeAt(0)
        layers.add(x); apply()
        scope.launch {
            try {
                // 换成新样式的那一帧比较久，等它画出来才开始计时
                withFrameNanos {}; withFrameNanos {}; var last = withFrameNanos { it }; val long = LENGTH / Motion.speed.coerceAtLeast(.2f)
                while (x.p < 1f && x in layers) withFrameNanos { val dt = ((it - last) / 1e6f).coerceIn(0f, 40f); last = it; x.watch(); x.p = min(1f, x.p + dt / if (x.fast) min(long, 150f) else long) }
            } finally { layers.remove(x) }
        }
    }
    /** 手指去做别的事了（滚动、返回、按键）：剩下的很快收完 */
    fun hurry() { for (x in layers) x.fast = true }
    /** 这里是不是会自己动的滑块、开关或颜色 */
    fun alive(p: Offset) = ghosts.any { g -> g.now()?.let { p.x in it.clip.left..it.clip.right && p.y in it.clip.top..it.clip.bottom } == true }

    fun draw(d: DrawScope) { for (i in layers.indices.reversed()) layers.getOrNull(i)?.let { one(d, it) } }
    private fun one(d: DrawScope, x: Layer) {
        val c = d.drawContext.canvas.nativeCanvas; val w = d.size.width; val h = d.size.height; val t = x.p; val size = IntSize(w.toInt(), h.toInt())
        // 卡片滚到哪里，照片里的那一块就跟到哪里
        val all = x.parts.map { p -> val n = p.node.now(size); val dx = (n?.pos?.x ?: 0f) - p.pos.x; val dy = (n?.pos?.y ?: 0f) - p.pos.y; if (n == null || abs(dx) < 3 && abs(dy) < 3) Piece(p.box, p.r, 0f, 0f) else Piece(n.box, p.r, dx, dy) }
        var ring: Shader? = null; var back = 1f
        if (x.kind == Kind.SPREAD) {
            val far = hypot(max(x.from.x, w - x.from.x), max(x.from.y, h - x.from.y)); val edge = w * .58f; val r = ease(t) * (far + edge)
            if (r >= 1f) { val a = max(0f, (r - edge) / r); val n = 8; val stops = FloatArray(n + 1) { a + (1 - a) * it / n }; ring = RadialGradient(x.from.x, x.from.y, r, IntArray(n + 1) { Ink.argb((ease((r * stops[it] - (r - edge)) / edge) * 255).toInt().coerceIn(0, 255), 0, 0, 0) }, stops, Shader.TileMode.CLAMP) }
        } else if (all.isEmpty()) back = 1 - ease(t) else {
            back = 1 - ease(t / .62f); val lo = x.parts.first().box.top; val run = max(1f, x.parts.last().box.top - lo)
            all.forEachIndexed { i, p -> p.a = 1 - ease((t - .22f - .3f * (x.parts[i].box.top - lo) / run) / .48f) }
        }
        val live = x.live.mapNotNull { o -> o.node.now()?.let { o to it } }; val cut = Path(); for ((_, g) in live) cut.addRoundRect(g.box, g.r, g.r, Path.Direction.CW)
        fun put(q: Path, a: Float, dx: Float, dy: Float) {
            if (a <= 0f) return; if (live.isNotEmpty()) q.op(cut, Path.Op.DIFFERENCE); m.setTranslate(dx, dy); x.soft.setLocalMatrix(m)
            paint.shader = ring?.let { ComposeShader(x.soft, it, PorterDuff.Mode.DST_IN) } ?: x.soft; paint.alpha = (a * 255).toInt(); c.drawPath(q, paint)
        }
        val rest = Path().also { it.fillType = Path.FillType.EVEN_ODD; it.addRect(0f, 0f, w, h, Path.Direction.CW) }
        if (x.kind == Kind.SPREAD && all.all { it.dx == 0f && it.dy == 0f }) put(rest, 1f, 0f, 0f) else {
            for (p in all) rest.addRoundRect(p.box, p.r, p.r, Path.Direction.CW); put(rest, back, 0f, 0f)
            for (p in all) put(Path().also { it.addRoundRect(p.box, p.r, p.r, Path.Direction.CW) }, p.a, p.dx, p.dy)
        }
        for ((o, g) in live) {
            val a = all.lastOrNull { it.box.contains(g.box.centerX(), g.box.centerY()) }?.a ?: back; if (a <= 0f || g.clip.isEmpty) continue
            veilPaint.alpha = (a * 255).toInt(); c.saveLayer(g.clip, veilPaint); c.clipRect(g.clip); c.clipPath(Path().also { it.addRoundRect(g.box, g.r, g.r, Path.Direction.CW) }); c.save(); c.translate(g.pos.x, g.pos.y)
            d.draw(d.drawContext.density, d.drawContext.layoutDirection, d.drawContext.canvas, g.size, null) { o.draw(this, g.at) }; c.restore()
            if (ring != null) { mask.shader = ring; c.drawRect(g.clip, mask) }; c.restore()
        }
    }
    private fun ease(t: Float) = if (t <= 0) 0f else if (t >= 1) 1f else .5f - cos(PI.toFloat() * t) / 2

    private suspend fun copy(): Bitmap? {
        val s = sheet ?: return null; want = true
        return try { withFrameNanos {}; withFrameNanos {}; s.toImageBitmap().asAndroidBitmap() } catch (e: CancellationException) { throw e } catch (_: Exception) { null } catch (_: OutOfMemoryError) { null } finally { want = false }
    }
    private suspend fun grab(a: Activity, size: IntSize): Bitmap? {
        val b = try { Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888) } catch (_: OutOfMemoryError) { return null }
        return withTimeoutOrNull(150) { suspendCancellableCoroutine { c ->
            try { PixelCopy.request(a.window, b, { r -> if (c.isActive) c.resume(b.takeIf { r == PixelCopy.SUCCESS }) }, android.os.Handler(android.os.Looper.getMainLooper())) }
            catch (_: IllegalArgumentException) { if (c.isActive) c.resume(null) }
        } }
    }
    companion object { const val LENGTH = 750f; val can: Boolean get() = Motion.on && Build.VERSION.SDK_INT >= 26 }
}
val LocalVeil = staticCompositionLocalOf<Veil?> { null }
/** 现在画的是哪一层画面：0 计算，1 换算首页，2 工具，3 设置，4 壁纸 */
val LocalDeck = staticCompositionLocalOf { 0 }

@Composable
fun VeilView(v: Veil) { if (v.on) Spacer(Modifier.fillMaxSize().drawBehind { v.draw(this) }) }
/** 装在整个画面上，过渡途中也拍得到底下干净的画面 */
fun Modifier.filmed(v: Veil) = drawWithContent { val s = v.sheet; if (v.want && s != null) { val whole = this; shot(s) { whole.drawContent() }; drawLayer(s) } else drawContent() }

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
    class Now(val pos: Offset, val box: RectF, val r: Float)
    private var me: LayoutCoordinates? = null
    override fun onAttach() { v.spots.add(this) }
    override fun onDetach() { v.spots.remove(this); me = null }
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { me = coordinates }
    fun now(size: IntSize): Now? {
        val c = me?.takeIf { it.isAttached } ?: return null; if (!live()) return null; val b = c.boundsInWindow(); if (b.width < 8 || b.height < 8 || b.right < 1 || b.bottom < 1 || b.left > size.width - 1 || b.top > size.height - 1) return null
        val d = c.size.width.toFloat().coerceAtLeast(1f); val k = b.width / d; val m = min(b.width, b.height) / 2
        return Now(c.positionInWindow(), RectF(b.left, b.top, b.right, b.bottom), min(m, if (pct >= 0) m * pct / 100f else r.value * requireDensity().density * k.coerceAtMost(1f)))
    }
}

/**
 * 会自己动的小东西（滑块、开关、颜色圆圈）。draw 要把整块画满，用的都是写它的那一刻的颜色；
 * 过渡时留着旧的那一个 draw，旧画面里的滑块就能继续动。draw 收到的是它在背景里的位置。out 是四周多画多少。
 */
@Composable
fun Modifier.ghost(r: Dp, out: Dp, moving: () -> Boolean, draw: DrawScope.(Offset) -> Unit): Modifier { val v = LocalVeil.current; return if (v == null) this else this then GhostElement(v, LocalDeck.current, LocalPage.current, r, out, moving, draw) }
private class GhostElement(val v: Veil, val deck: Int, val page: Page?, val r: Dp, val out: Dp, val moving: () -> Boolean, val draw: DrawScope.(Offset) -> Unit) : ModifierNodeElement<GhostNode>() {
    override fun create() = GhostNode(v, deck, page, r, out, moving, draw)
    override fun update(node: GhostNode) { node.deck = deck; node.page = page; node.r = r; node.out = out; node.moving = moving; node.draw = draw }
    override fun equals(other: Any?) = other is GhostElement && other.v === v && other.deck == deck && other.page === page && other.r == r && other.out == out && other.moving === moving && other.draw === draw
    override fun hashCode() = draw.hashCode()
    override fun InspectorInfo.inspectableProperties() { name = "ghost" }
}
class GhostNode(private val v: Veil, var deck: Int, var page: Page?, var r: Dp, var out: Dp, var moving: () -> Boolean, var draw: DrawScope.(Offset) -> Unit) : Modifier.Node(), GlobalPositionAwareModifierNode {
    class Now(val pos: Offset, val size: Size, val box: RectF, val clip: RectF, val r: Float, val at: Offset)
    private var me: LayoutCoordinates? = null
    override fun onAttach() { v.ghosts.add(this) }
    override fun onDetach() { v.ghosts.remove(this); me = null }
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { me = coordinates }
    fun now(): Now? {
        val c = me?.takeIf { it.isAttached } ?: return null; val b = c.boundsInWindow(); if (b.width < 2 || b.height < 2) return null; val k = requireDensity().density; val o = out.value * k; val p = c.positionInWindow(); val w = c.size.width.toFloat(); val h = c.size.height.toFloat()
        // 被标题栏挡住的那一边不多画
        fun edge(a: Float, z: Float) = if (abs(a - z) < 1f) o else 0f
        val clip = RectF(b.left - edge(b.left, p.x), b.top - edge(b.top, p.y), b.right + edge(b.right, p.x + w), b.bottom + edge(b.bottom, p.y + h))
        return Now(p, Size(w, h), RectF(p.x - o, p.y - o, p.x + w + o, p.y + h + o), clip, r.value * k, page?.where(c) ?: p)
    }
}
/** 卡片的底，给上面的 draw 垫着：玻璃时切对应的那一块，扁平就是卡片的颜色 */
fun DrawScope.floor(kit: GlassKit?, flat: androidx.compose.ui.graphics.Color, at: Offset, out: Dp) {
    val o = out.toPx(); val w = size.width + 2 * o; val h = size.height + 2 * o; if (kit == null) { drawRect(flat, Offset(-o, -o), Size(w, h)); return }
    val c = drawContext.canvas.nativeCanvas; c.save(); c.clipRect(-o, -o, size.width + o, size.height + o); if (canLiquid) kit.wet?.flat(c, at.x, at.y); c.translate(-o, -o); kit.floor(c, at.x - o, at.y - o, w, h, false); c.restore()
}
