package io.github.anshi1014.miuicalc

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 滑块的手感，位置用格数算（0 是第一格）。按在滑块上就原地抓住；按在别处，滑块会在手指走开的头一段慢慢追上来。
 */
class ThumbDrag(private val n: Int) {
    private var gap = 0f; private var keep = true; private var from = 0f; private var far = 0f
    /** thumb 滑块现在的位置，finger 手指在第几格（可以有小数，格子中间是 .5） */
    fun begin(thumb: Float, finger: Float) { gap = thumb - (finger - .5f); keep = abs(gap) <= .5f; from = finger; far = 0f }
    fun move(finger: Float): Float { far = max(far, abs(finger - from)); return (finger - .5f + gap * if (keep) 1f else max(0f, 1 - far / .35f)).coerceIn(0f, n - 1f) }
    /** 放手后停在哪一格；v 是每秒几格 */
    fun land(at: Float, v: Float) = (at + (v * .08f).coerceIn(-.6f, .6f)).roundToInt().coerceIn(0, n - 1)
}

/** 松手那一刻手指在哪里。拨得很快时，最后一段路只写在“松手”这个事件里，不看它就会停在半路 */
fun AwaitPointerEventScope.lastX(id: androidx.compose.ui.input.pointer.PointerId): Float? = currentEvent.changes.find { it.id == id && !it.pressed }?.position?.x

/** 点按选一格，横着拖就移动滑块；上下滑的手势留给外面的列表 */
suspend fun PointerInputScope.segmentTouch(n: Int, pad: Float, at: () -> Float, start: () -> Unit, move: (Float) -> Unit, end: (Int, Float) -> Unit, hold: (Boolean) -> Unit = {}, tap: (Int) -> Unit) = awaitEachGesture {
    try { oneTouch(n, pad, at, start, move, end, hold, tap) } finally { hold(false) }
}
private suspend fun AwaitPointerEventScope.oneTouch(n: Int, pad: Float, at: () -> Float, start: () -> Unit, move: (Float) -> Unit, end: (Int, Float) -> Unit, hold: (Boolean) -> Unit, tap: (Int) -> Unit) {
    val down = awaitFirstDown(requireUnconsumed = false); val slot = (size.width - 2 * pad) / n; if (slot <= 0) return; hold(true)
    fun cell(x: Float) = (x - pad) / slot
    val first = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }
    if (first == null) { val c = currentEvent.changes.find { it.id == down.id }; if (c != null && c.changedToUp() && c.position.y in 0f..size.height.toFloat()) { c.consume(); tap(cell(c.position.x).toInt().coerceIn(0, n - 1)) }; return }
    val d = ThumbDrag(n); val speed = VelocityTracker(); var pos = at(); d.begin(pos, cell(down.position.x)); start()
    speed.addPosition(down.uptimeMillis, down.position); speed.addPosition(first.uptimeMillis, first.position); pos = d.move(cell(first.position.x)); move(pos)
    horizontalDrag(down.id) { speed.addPosition(it.uptimeMillis, it.position); pos = d.move(cell(it.position.x)); move(pos); it.consume() }
    lastX(down.id)?.let { pos = d.move(cell(it)); move(pos) }
    val v = speed.calculateVelocity().x / slot; end(d.land(pos, v), v)
}

/** 设置和换算工具里的分段选择。放手才套用，拖过每一格会振一下 */
@Composable
fun Segment(b: Board, names: List<String>, index: Int, modifier: Modifier = Modifier, wall: Boolean = false, pick: (Int) -> Unit) {
    val scope = rememberCoroutineScope(); val kit = LocalPage.current?.kit; val glass = LocalPage.current != null; val dark = kit?.dark == true
    val track = if (!glass) MiuixTheme.colorScheme.surface else if (wall) Color.Transparent else if (dark) Color(0x14FFFFFF) else Color(0x12000000); val thumb = if (!glass) MiuixTheme.colorScheme.surfaceContainer else if (dark) Color(0x2EFFFFFF) else Color(0xE6FFFFFF)
    // 前后两个位置用不同的弹簧，滑块移动时会稍微拉长
    val head = remember { Animatable(index.toFloat()) }; val tail = remember { Animatable(index.toFloat()) }; var hover by remember { mutableIntStateOf(index) }
    val now by rememberUpdatedState(index); val go by rememberUpdatedState(pick)
    val wet = kit?.wet != null; var held by remember { mutableStateOf(false) }; val gliding by remember { androidx.compose.runtime.derivedStateOf { abs(head.value - hover) > .03f } }; val press = pressed(held || wet && gliding, wet)
    val spot: androidx.compose.ui.graphics.drawscope.DrawScope.() -> androidx.compose.ui.geometry.Rect = { val p = 5.dp.toPx(); val w = (size.width - 2 * p) / names.size; val a = min(head.value, tail.value); val z = min(max(head.value, tail.value), a + .3f); androidx.compose.ui.geometry.Rect(p + a.coerceAtLeast(0f) * w, p, p + (z.coerceAtMost(names.size - 1f) + 1) * w, size.height - p) }
    val card = MiuixTheme.colorScheme.surfaceContainer; val ink = MiuixTheme.colorScheme.onBackground; val dim = MiuixTheme.colorScheme.onSurfaceVariantSummary; val busy = remember { { held || head.isRunning || tail.isRunning } }
    val measurer = rememberTextMeasurer(); val style = MiuixTheme.textStyles.main; val face = remember(measurer, style, names, androidx.compose.ui.platform.LocalDensity.current) { Words(measurer, style, names) }
    val words: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
        val p = 5.dp.toPx(); val w = (size.width - 2 * p) / names.size
        for (i in names.indices) { val on = i == hover; val t = face.of(i, on, w - 2 * p); val x = p + w * (i + .5f); val z = if (on && !wet) 1 - .032f * press.value else 1f; scale(z, Offset(x, size.height / 2)) { drawText(t, if (on) ink else dim, Offset(x - t.size.width / 2f, (size.height - t.size.height) / 2f)) } }
    }
    fun settle(i: Int, v: Float = 0f) { hover = i; slide(scope, head, tail, i.toFloat(), v) }
    LaunchedEffect(index) { settle(index) }
    Box(modifier.height(45.dp).pointerInput(names.size) {
        segmentTouch(names.size, 5.dp.toPx(), { head.value }, { b.haptic() }, { x ->
            val i = x.roundToInt(); if (i != hover) { hover = i; b.haptic() }; scope.launch { head.snapTo(x) }; scope.launch { if (Motion.on) tail.animateTo(x, spring(1f, 900f)) else tail.snapTo(x) }
        }, { i, v -> settle(i, v); if (i != now) go(i) }, { held = it }) { i -> settle(i); if (i != now) { b.haptic(); go(i) } }
    }.droplet({ press.value }, spot, { drawRoundRect(track, cornerRadius = CornerRadius(13.dp.toPx())) }, { left ->
        val t = spot(this); val q = if (wet) 0f else press.value; val sx = Press.SIDE.dp.toPx() / 2 * q; val sy = t.height * Press.THUMB / 2 * q
        drawRoundRect(thumb.copy(alpha = thumb.alpha * left), Offset(t.left + sx, t.top + sy), Size(t.width - 2 * sx, t.height - 2 * sy), CornerRadius(8.dp.toPx()))
    }, { page, x, y ->
        // 水滴底下：工具页是玻璃条，设置页是卡片
        val c = drawContext.canvas.nativeCanvas; val m = 14.dp.toPx(); if (wall) page.kit?.draw(c, Pane.PILL, x, y, size.width, size.height, 13.dp.toPx()) else { c.save(); c.translate(-m, -m); page.kit?.floor(c, x - m, y - m, size.width + 2 * m, size.height + 2 * m, page.inset); c.restore() }
    }, thumb, .2f).ghost(if (wet) 0.dp else 13.dp, if (wet && !wall) 8.dp else 0.dp, busy) { at ->
        if (wall) { if (kit == null) drawRect(track) else kit.draw(drawContext.canvas.nativeCanvas, Pane.PILL, at.x, at.y, size.width, size.height, 13.dp.toPx()) } else floor(kit, card, at, if (wet) 8.dp else 0.dp)
        drawRoundRect(track, cornerRadius = CornerRadius(13.dp.toPx())); val t = spot(this); val q = press.value; val r = 8.dp.toPx()
        if (wet) { val a = q.coerceIn(0f, 1f); val gx = min(t.width * .3f, 20.dp.toPx()) * q / 2; val gy = t.height * .3f * q / 2; val round = CornerRadius(r + ((t.height / 2 + gy) - r) * a); val o = Offset(t.left - gx, t.top - gy); val z = Size(t.width + 2 * gx, t.height + 2 * gy); drawRoundRect(thumb.copy(alpha = thumb.alpha * (1 - .8f * a)), o, z, round); drawRoundRect(Color.White.copy(alpha = .5f * a), o, z, round, androidx.compose.ui.graphics.drawscope.Stroke(density)) }
        else { val sx = Press.SIDE.dp.toPx() / 2 * q; val sy = t.height * Press.THUMB / 2 * q; drawRoundRect(thumb, Offset(t.left + sx, t.top + sy), Size(t.width - 2 * sx, t.height - 2 * sy), CornerRadius(r)) }
        words(this)
    }) {
        Spacer(Modifier.fillMaxSize().drawBehind(words))
        Row(Modifier.fillMaxSize().padding(horizontal = 5.dp)) {
            names.forEachIndexed { i, t -> Spacer(Modifier.weight(1f).fillMaxHeight().semantics { role = Role.Tab; selected = i == index; text = androidx.compose.ui.text.AnnotatedString(t); onClick { go(i); true } }) }
        }
    }
}
/** 分段按钮上的字：放得下就用 14sp，放不下就一点点缩小 */
private class Words(private val m: TextMeasurer, private val style: TextStyle, private val names: List<String>) {
    private val kept = arrayOfNulls<TextLayoutResult>(names.size * 2); private var wide = -1f
    fun of(i: Int, bold: Boolean, w: Float): TextLayoutResult {
        if (w != wide) { kept.fill(null); wide = w }; val k = i * 2 + if (bold) 1 else 0
        return kept[k] ?: run { var z = 14f; var r: TextLayoutResult; while (true) { r = m.measure(names[i], style.merge(TextStyle(fontSize = z.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)), softWrap = false, maxLines = 1); if (r.size.width <= w || z <= 9f) break; z -= .5f }; r }.also { kept[k] = it }
    }
}
private fun slide(scope: CoroutineScope, head: Animatable<Float, *>, tail: Animatable<Float, *>, to: Float, v: Float) {
    if (!Motion.on) { scope.launch { head.snapTo(to) }; scope.launch { tail.snapTo(to) }; return }
    val k = Motion.speed * Motion.speed; scope.launch { head.animateTo(to, spring(.82f, 700f * k), v) }; scope.launch { tail.animateTo(to, spring(1f, 420f * k)) }
}

/** 按下去的程度，0 到 1。按下快，放手慢一点，都不弹 */
@Composable
fun pressed(on: Boolean, wet: Boolean = false): State<Float> { val k = Motion.speed * Motion.speed; return animateFloatAsState(if (on && Motion.on) 1f else 0f, if (!Motion.on) snap() else if (wet) spring(.55f, 320f * k) else spring(Press.DAMP, (if (on) Press.DOWN else Press.UP) * k), label = "press") }
