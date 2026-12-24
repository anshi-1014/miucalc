package io.github.anshi1014.miuicalc

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 图标外框在“无框、有框、整块”之间变形。
 * 每个图标有两个弹簧：e 是小框长出来多少，m 是往旁边撑开、跟别的连起来多少。离中间越远的越慢一点。
 */
class Morph(frame: Int, private val n: Int) {
    private val e = Array(n) { Spring(if (frame > 0) 1f else 0f) }; private val m = Array(n) { Spring(if (frame == 2) 1f else 0f) }
    private val wait = FloatArray(n); private val eTo = FloatArray(n) { e[it].v }; private val mTo = FloatArray(n) { m[it].v }
    /** 收起来的图标只有“有框”时才有框 */
    private val g = Spring(if (frame == 1) 1f else 0f)
    var now = frame; private set
    var tick by mutableIntStateOf(0); private set

    fun grow(i: Int, gone: Boolean) = if (gone) g.v else e[i].v
    fun join(i: Int, gone: Boolean) = if (gone) 0f else m[i].v.coerceIn(0f, 1f)
    val whole: Float get() { var s = 1f; for (x in m) s = min(s, x.v); return s }
    val shown: Float get() { var s = 0f; for (x in e) s += x.v; return s / n }
    /** 整块有多清楚：小框都快连起来时才慢慢盖上去 */
    val panel: Float get() = ((whole - .55f) / .42f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

    /** slot 是每个图标现在排第几个 */
    fun to(f: Int, cols: Int, slot: IntArray, rows: Int) {
        val was = now; now = f; g.to(if (f == 1) 1f else 0f, 260f, .8f)
        for (i in 0 until n) {
            val k = slot[i].coerceAtLeast(0); val q = hypot(k % cols - (cols - 1) / 2f, (k / cols - (rows - 1) / 2f) * .9f)
            if (was == 0 && e.all { it.v < .02f }) m[i].snap(if (f == 2) 1f else 0f)
            wait[i] = if (was == 0 && f == 2 || f == 0 && was == 2) 0f else q * .024f; eTo[i] = if (f > 0) 1f else 0f; mTo[i] = if (f == 2) 1f else if (f == 1) 0f else m[i].t
        }
        if (!Motion.on) { for (i in 0 until n) { e[i].snap(eTo[i]); m[i].snap(mTo[i]) }; g.snap(g.t); wait.fill(0f) }; tick++
    }
    /** 还在动就返回 true */
    fun step(dt: Float): Boolean {
        var go = g.step(dt)
        for (i in 0 until n) {
            if (wait[i] > 0) { wait[i] -= dt * Motion.speed; go = true; if (wait[i] > 0) { e[i].step(dt); m[i].step(dt); continue } }
            e[i].to(eTo[i], 260f, .74f); m[i].to(mTo[i], 230f, .9f); go = e[i].step(dt) or m[i].step(dt) or go
        }
        tick++; return go
    }
}

@Composable
fun rememberMorph(frame: Int, n: Int, cols: Int, rows: Int, slot: () -> IntArray): Morph {
    val x = remember { Morph(frame, n) }
    LaunchedEffect(frame) { if (frame != x.now) x.to(frame, cols, slot(), rows); var last = withFrameNanos { it }; while (true) { val t = withFrameNanos { it }; val dt = ((t - last) / 1e9f).coerceIn(.001f, .034f); last = t; if (!x.step(dt)) break } }
    return x
}

/** 外框的底往外多留这么多，撑开和影子才不会被切掉 */
private val ROOM = 16.dp
/**
 * 一个图标后面的框。size 是格子去掉四边 4dp 之后的大小；r 是有框时的圆角；
 * edge 返回整块在这个图标坐标里的位置和圆角，连起来时外面四个角要跟着整块。
 */
@Composable
fun TileBack(x: Morph, i: Int, gone: Boolean, r: () -> Float, modifier: Modifier, edge: () -> Pair<Rect, Float>) {
    val page = LocalPage.current; val flat = MiuixTheme.colorScheme.surfaceContainer; val cut = remember { Path() }
    Spacer(modifier.layout { a, k -> val o = ROOM.roundToPx(); val p = a.measure(Constraints.fixed(k.maxWidth + 2 * o, k.maxHeight + 2 * o)); layout(k.maxWidth, k.maxHeight) { p.place(-o, -o) } }
        .graphicsLayer { x.tick; val a = x.grow(i, gone).coerceIn(0f, 1f); alpha = if (!gone && x.panel >= 1f) 0f else a; compositingStrategy = CompositingStrategy.ModulateAlpha }
        .then(BackElement(page) { at ->
            x.tick; page?.tick?.invoke(); val e = x.grow(i, gone); val m = x.join(i, gone); if (e < .004f || !gone && x.panel >= 1f) return@BackElement
            val o = ROOM.toPx(); val pad = 4.dp.toPx() * m; val s = (.55f + .45f * e) * (1 - m) + m; val w = (size.width - 2 * o + 2 * pad) * s; val h = (size.height - 2 * o + 2 * pad) * s; val l = (size.width - w) / 2; val t = (size.height - h) / 2; val q = r() * (1 - m) * s
            val body: DrawScope.() -> Unit = {
                val k = page?.kit
                if (page == null) drawRoundRect(flat, Offset(l, t), Size(w, h), CornerRadius(q))
                else if (k != null) { val p = at; val c = drawContext.canvas.nativeCanvas; c.save(); c.translate(l, t); k.draw(c, if (k.flat) Pane.CARD else Pane.KEY, p.x + l, p.y + t, w, h, q, page.inset); c.restore() }
            }
            if (m < .01f) body() else { val (b, c) = edge(); cut.rewind(); cut.addRoundRect(RoundRect(b.translate(o, o), CornerRadius(c * m))); clipPath(cut) { body() } }
        }))
}

/** 像 pane 一样，位置一变就马上重画，滚动时玻璃里的背景不会慢一拍 */
private class BackElement(val page: Page?, val draw: DrawScope.(Offset) -> Unit) : ModifierNodeElement<BackNode>() {
    override fun create() = BackNode(page, draw)
    override fun update(node: BackNode) { node.page = page; node.draw = draw; node.invalidateDraw() }
    override fun equals(other: Any?) = other is BackElement && other.page === page && other.draw === draw
    override fun hashCode() = draw.hashCode()
    override fun InspectorInfo.inspectableProperties() { name = "tileBack" }
}
private class BackNode(var page: Page?, var draw: DrawScope.(Offset) -> Unit) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var me: LayoutCoordinates? = null; private var at = Offset.Zero
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { me = coordinates; if ((page ?: return).where(coordinates) != at) invalidateDraw() }
    override fun ContentDrawScope.draw() { at = page?.where(me) ?: Offset.Zero; draw(at); drawContent() }
}
