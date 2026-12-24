package io.github.anshi1014.miuicalc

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
 * 换样式和深浅色会先等滑块、开关停好才拍，所以不会有东西停在半路。
 * 过渡途中手指一碰，旧画面马上淡掉，碰到的是真的画面。连着换主题色时可以叠几层，各自散开。
 */
object Dbg { var v = 0 }
class Veil {
    enum class Kind { LAYERS, SPREAD }      // 先背景后按键；从点的地方散开
    private class Part(val path: Path, val top: Float)
    private class Old(val node: GhostNode, val draw: DrawScope.(Offset) -> Unit)
    private class Layer(shot: Bitmap, val kind: Kind, val from: Offset, val parts: List<Part>, val rest: Path, val olds: List<Old>) {
        var p by mutableFloatStateOf(0f); var out by mutableFloatStateOf(1f); var fast = false; val live = LinkedHashSet<Old>(); val soft = BitmapShader(shot, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        fun watch() { for (o in olds) if (o.node.moving()) live.add(o) }
    }

    /** 从旧到新；旧的盖在最上面 */
    private val layers = mutableStateListOf<Layer>()
    val on: Boolean get() = layers.isNotEmpty()
    /** 手指最后点在哪里，散开时从这里开始；手指现在有没有按着 */
    var at = Offset.Zero; var finger = false
    val spots = ArrayList<SpotNode>(); val ghosts = ArrayList<GhostNode>(); val movers = ArrayList<MoverNode>()
    /** 盖在列表上面的标题栏，藏在它后面的卡片不能算进来 */
    var lid: LidNode? = null
    /** 过渡途中又要拍照时，用它拍底下的画面，不会拍到还没走完的那几层 */
    var sheet: GraphicsLayer? = null; var want by mutableStateOf(false); private set
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /** 等滑块和开关停好。手指还按着就一直等 */
    suspend fun settle() { withFrameNanos {}; withFrameNanos {}; val t0 = withFrameNanos { it }; while (movers.any { !it.list && it.moving() }) { val t = withFrameNanos { it }; if (!finger && t - t0 > 1.5e9f / Motion.speed.coerceAtLeast(.2f)) break } }

    /** 拍好照就换（apply），然后开始过渡。换之前都可以取消，取消了就当没有这一次 */
    suspend fun shift(scope: CoroutineScope, a: Activity?, size: IntSize, how: Kind, from: Offset, deck: Int, apply: () -> Unit) {
        if (Dbg.v == 1 || a == null || !can || size.width < 1 || size.height < 1) { apply(); return }
        val clean = if (on) copy() else null; val shot = clean ?: grab(a, size); currentCoroutineContext().ensureActive(); if (shot == null) { apply(); return }
        if (clean == null) layers.clear()
        val cap = lid?.box(deck); val parts = if (how == Kind.SPREAD) emptyList() else spots.mapNotNull { if (it.deck == deck) it.now(size, cap)?.let { n -> Part(n, it.top) } else null }.sortedBy { it.top }
        val rest = Path().also { it.addRect(0f, 0f, size.width.toFloat(), size.height.toFloat(), Path.Direction.CW) }; if (parts.isNotEmpty()) { val all = Path(); for (p in parts) all.addPath(p.path); rest.op(all, Path.Op.DIFFERENCE) }
        val x = Layer(shot, how, from, parts, rest, if (how == Kind.SPREAD && Dbg.v != 2) ghosts.filter { it.deck == deck }.map { Old(it, it.draw) } else emptyList()); x.watch()
        // 正在滚动或按着的时候不慢慢变，很快淡过去就好
        if (movers.any { it.moving() } || finger) x.fast = true
        if (layers.size >= 3) layers.first().fast = true; while (layers.size >= 5) layers.removeAt(0)
        layers.add(x); apply()
        scope.launch {
            try {
                // 换成新样式的那一帧比较久，等它画出来才开始计时
                withFrameNanos {}; withFrameNanos {}; var last = withFrameNanos { it }; val long = LENGTH / Motion.speed.coerceAtLeast(.2f)
                while (x.p < 1f && x.out > 0f && x in layers) withFrameNanos { val dt = ((it - last) / 1e6f).coerceIn(0f, 40f); last = it; x.watch(); if (x.fast) x.out = max(0f, x.out - dt / 80f) else x.p = min(1f, x.p + dt / long) }
            } finally { layers.remove(x) }
        }
    }
    /** 手指去做别的事了（滚动、拖滑块、返回、按键）：旧画面马上淡掉 */
    fun hurry() { for (x in layers) x.fast = true }
    /** 连着点主题色时不用赶，几个颜色一圈接一圈散开 */
    fun alive(p: Offset) = layers.all { it.kind == Kind.SPREAD } && ghosts.any { g -> g.now()?.let { p.x in it.clip.left..it.clip.right && p.y in it.clip.top..it.clip.bottom } == true }

    fun draw(d: DrawScope) { for (i in layers.indices.reversed()) layers.getOrNull(i)?.let { one(d, it) } }
    private fun one(d: DrawScope, x: Layer) {
        val c = d.drawContext.canvas.nativeCanvas; val w = d.size.width; val h = d.size.height; val t = x.p; val out = x.out; paint.shader = x.soft
        fun put(q: Path, a: Float) { val n = (a * out * 255).toInt(); if (n > 0) { paint.alpha = n; c.drawPath(q, paint) } }
        if (x.kind == Kind.LAYERS) {
            if (x.parts.isEmpty()) return put(x.rest, 1 - ease(t)); put(x.rest, 1 - ease(t / .62f)); val lo = x.parts.first().top; val run = max(1f, x.parts.last().top - lo)
            for (p in x.parts) put(p.path, 1 - ease((t - .22f - .3f * (p.top - lo) / run) / .48f)); return
        }
        var ring: Shader? = null; val far = hypot(max(x.from.x, w - x.from.x), max(x.from.y, h - x.from.y)); val edge = w * .58f; val r = ease(t) * (far + edge)
        if (r >= 1f) { val a = max(0f, (r - edge) / r); val n = 8; val stops = FloatArray(n + 1) { a + (1 - a) * it / n }; ring = RadialGradient(x.from.x, x.from.y, r, IntArray(n + 1) { Ink.argb((ease((r * stops[it] - (r - edge)) / edge) * 255).toInt().coerceIn(0, 255), 0, 0, 0) }, stops, Shader.TileMode.CLAMP) }
        // 正在动的颜色圆圈不用照片，用旧的颜色继续画。圆圈很小，整个用同一个透明度就好
        val live = x.live.mapNotNull { o -> o.node.now()?.takeIf { !it.clip.isEmpty }?.let { o to it } }; c.save()
        if (Build.VERSION.SDK_INT >= 26) for ((_, g) in live) c.clipOutPath(Path().also { it.addCircle(g.box.centerX(), g.box.centerY(), g.box.width() / 2, Path.Direction.CW) })
        if (ring != null) paint.shader = ComposeShader(x.soft, ring, PorterDuff.Mode.DST_IN); paint.alpha = (out * 255).toInt(); c.drawRect(0f, 0f, w, h, paint); c.restore()
        for ((o, g) in live) {
            val a = (if (r < 1f) 1f else ease((hypot(g.box.centerX() - x.from.x, g.box.centerY() - x.from.y) - (r - edge)) / edge)) * out; if (a < .01f) continue
            c.saveLayerAlpha(g.clip, (a * 255).toInt()); c.clipPath(Path().also { it.addCircle(g.box.centerX(), g.box.centerY(), g.box.width() / 2, Path.Direction.CW) }); c.translate(g.pos.x, g.pos.y)
            d.draw(d.drawContext.density, d.drawContext.layoutDirection, d.drawContext.canvas, g.size, null) { o.draw(this, g.at) }; c.restore()
        }
    }
    private fun ease(t: Float) = if (t <= 0) 0f else if (t >= 1) 1f else .5f - cos(PI.toFloat() * t) / 2

    private suspend fun copy(): Bitmap? {
        val s = sheet ?: return null; want = true
        return try { withFrameNanos {}; withFrameNanos {}; s.toImageBitmap().asAndroidBitmap() } catch (e: CancellationException) { throw e } catch (_: Exception) { null } catch (_: OutOfMemoryError) { null } finally { want = false }
    }
    private suspend fun grab(a: Activity, size: IntSize): Bitmap? {
        val b = try { Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888) } catch (_: OutOfMemoryError) { return null }
        return withTimeoutOrNull(700) { suspendCancellableCoroutine { c ->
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
fun VeilView(v: Veil) { if (v.on && Dbg.v != 7) Spacer(Modifier.fillMaxSize().drawBehind { v.draw(this) }) }
/** 装在整个画面上，过渡途中也拍得到底下干净的画面 */
fun Modifier.filmed(v: Veil) = if (Dbg.v == 6) this else drawWithContent { val s = v.sheet; if (v.want && s != null) { val whole = this; shot(s) { whole.drawContent() }; drawLayer(s) } else drawContent() }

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
    val top: Float get() = me?.takeIf { it.isAttached }?.positionInWindow()?.y ?: 0f
    /** 这一块的形状。露在外面的才算；被标题栏或屏幕边缘切掉的那一边是直的 */
    fun now(size: IntSize, lid: RectF?): Path? {
        val c = me?.takeIf { it.isAttached } ?: return null; if (!live()) return null; val b = c.boundsInWindow(); if (b.width < 8 || b.height < 8 || b.right < 1 || b.bottom < 1 || b.left > size.width - 1 || b.top > size.height - 1) return null
        val p = c.positionInWindow(); val w = c.size.width.toFloat(); val h = c.size.height.toFloat(); val under = lid != null && !(p.y >= lid.top - 1 && p.y + h <= lid.bottom + 1); val y = if (under) max(b.top, lid!!.bottom) else b.top; if (b.bottom - y < 2) return null
        // 按下去缩小的按键也用缩小后的大小
        val whole = b.width < w - 1 || b.height < h - 1; val box = if (whole && b.left > 1 && b.right < size.width - 1 && b.top > 1 && b.bottom < size.height - 1 && !under) RectF(b.left, b.top, b.right, b.bottom) else RectF(p.x, p.y, p.x + w, p.y + h)
        val m = min(box.width(), box.height()) / 2; val r = min(m, if (pct >= 0) m * pct / 100f else r.value * requireDensity().density); val q = Path(); q.addRoundRect(box, r, r, Path.Direction.CW)
        if (y > box.top || b.left > box.left || b.right < box.right || b.bottom < box.bottom) q.op(Path().also { it.addRect(b.left, y, b.right, b.bottom, Path.Direction.CW) }, Path.Op.INTERSECT); return q
    }
}
/** 盖在列表上面的那一条 */
@Composable
fun Modifier.lid(): Modifier { val v = LocalVeil.current; return if (v == null) this else this then LidElement(v, LocalDeck.current) }
private data class LidElement(val v: Veil, val deck: Int) : ModifierNodeElement<LidNode>() { override fun create() = LidNode(v, deck); override fun update(node: LidNode) { node.deck = deck }; override fun InspectorInfo.inspectableProperties() { name = "lid" } }
class LidNode(private val v: Veil, var deck: Int) : Modifier.Node(), GlobalPositionAwareModifierNode {
    private var me: LayoutCoordinates? = null
    override fun onAttach() { v.lid = this }
    override fun onDetach() { if (v.lid === this) v.lid = null; me = null }
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { me = coordinates }
    fun box(d: Int) = me?.takeIf { it.isAttached && d == deck }?.boundsInWindow()?.let { RectF(it.left, it.top, it.right, it.bottom) }
}
/** 会动的滑块和开关（list 是滚动的列表）：过渡要等它停好 */
@Composable
fun Modifier.mover(moving: () -> Boolean, list: Boolean = false): Modifier { val v = LocalVeil.current; return if (v == null) this else this then MoverElement(v, moving, list) }
private data class MoverElement(val v: Veil, val moving: () -> Boolean, val list: Boolean) : ModifierNodeElement<MoverNode>() { override fun create() = MoverNode(v, moving, list); override fun update(node: MoverNode) { node.moving = moving; node.list = list }; override fun InspectorInfo.inspectableProperties() { name = "mover" } }
class MoverNode(private val v: Veil, var moving: () -> Boolean, var list: Boolean) : Modifier.Node() { override fun onAttach() { v.movers.add(this) }; override fun onDetach() { v.movers.remove(this) } }

/**
 * 会自己动的小东西（颜色圆圈）。draw 要把整块画满，用的都是写它的那一刻的颜色；
 * 过渡时留着旧的那一个 draw，旧画面里的圆圈就能继续动。draw 收到的是它在背景里的位置。out 是四周多画多少。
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
