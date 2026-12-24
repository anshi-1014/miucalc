package io.github.anshi1014.miuicalc

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/* 液态玻璃样式的开关和滑杆：滑块平常是白的，按住或移动时变成一滴水 */

private const val TW = 38; private const val TH = 24
private fun DrawScope.pill(c: Color, l: Float, t: Float, w: Float, h: Float) = drawRoundRect(c, Offset(l, t), Size(w, h), CornerRadius(h / 2))
/** 白色滑块和它的淡影子 */
private fun DrawScope.knob(b: Rect, left: Float) { if (left <= 0f) return; for (i in 1..3) pill(Color.Black.copy(alpha = .035f * left), b.left - i * .7f * density, b.top - i * .7f * density + density, b.width + i * 1.4f * density, b.height + i * 1.4f * density); pill(Color.White.copy(alpha = left), b.left, b.top, b.width, b.height) }
/** 水滴底下的卡片 */
private fun DrawScope.below(page: Page, x: Float, y: Float) { val c = drawContext.canvas.nativeCanvas; val m = 20.dp.toPx(); c.save(); c.translate(-m, -m); page.kit?.floor(c, x - m, y - m, size.width + 2 * m, size.height + 2 * m, page.inset); c.restore() }

/** 开关。平常是 miuix 的样子，液态玻璃时滑块会变成一滴水 */
@Composable
fun Toggle(on: Boolean, set: (Boolean) -> Unit, title: String, summary: String? = null) {
    val page = LocalPage.current; val kit = page?.kit; val wet = kit?.wet != null; val cs = MiuixTheme.colorScheme; val feel = LocalHapticFeedback.current
    val at = remember { Animatable(if (on) 1f else 0f) }; val scope = rememberCoroutineScope(); val now by rememberUpdatedState(on); val go by rememberUpdatedState({ v: Boolean -> feel.performHapticFeedback(if (v) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff); set(v) }); var held by remember { mutableStateOf(false) }
    val glide = if (wet) spring<Float>(.8f, 420f) else spring(.6f, 330f); val move by rememberUpdatedState(glide)
    val moving by remember { derivedStateOf { abs(at.value - at.targetValue) > .04f } }; val drop = pressed(wet && (held || moving), true); val grow = animateFloatAsState(if (held && !wet && Motion.on) 1.127f else 1f, spring(.6f, 987f), label = "grow"); val busy = remember { { held || at.isRunning } }
    val dark = kit?.dark == true; val ink = cs.primary; val off = if (!wet) cs.secondary else if (dark) Color(0x33FFFFFF) else Color(0x24000000); val dotOn = cs.onPrimary; val dotOff = cs.onSecondary; val card = cs.surfaceContainer; val inset = page?.inset == true
    LaunchedEffect(on) { if (Motion.on) at.animateTo(if (on) 1f else 0f, move) else at.snapTo(if (on) 1f else 0f) }
    val track: DrawScope.() -> Unit = { val k = at.value.coerceIn(0f, 1f); if (wet) { pill(off, 0f, 0f, size.width, size.height); if (k > 0) pill(ink.copy(alpha = ink.alpha * k), 0f, 0f, size.width, size.height) } else pill(lerp(off, ink, k), 0f, 0f, size.width, size.height) }
    val spot: DrawScope.() -> Rect = { val g = 2.dp.toPx(); val x = g + at.value * 20.dp.toPx(); Rect(x, g, x + TW.dp.toPx(), g + TH.dp.toPx()) }
    val thumb: DrawScope.(Float) -> Unit = { left -> if (wet) knob(spot(this), left) else drawCircle(lerp(dotOff, dotOn, at.value.coerceIn(0f, 1f)), 10.dp.toPx() * grow.value, Offset((14 + 21 * at.value).dp.toPx(), size.height / 2)) }
    Row(Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = { go(it) }).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = if (wet) 14.dp else 8.dp)) { Text(title, style = MiuixTheme.textStyles.headline1, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium); if (summary != null) Text(summary, color = cs.onSurfaceVariantSummary, style = MiuixTheme.textStyles.body2) }
        Box(Modifier.size(if (wet) 62.dp else 49.dp, 28.dp).pointerInput(wet) {
            val run = (if (wet) 20 else 21).dp.toPx()
            awaitEachGesture {
                val d = awaitFirstDown(requireUnconsumed = false); held = true
                try {
                    val f = awaitHorizontalTouchSlopOrCancellation(d.id) { c, _ -> c.consume() } ?: return@awaitEachGesture
                    var x = at.value; val x0 = x; val s = d.position.x; val lo = if (wet) -.1f else 0f
                    fun to(v: Float) { x = (x0 + (v - s) / run).coerceIn(lo, 1 - lo); scope.launch { at.snapTo(x) } }
                    to(f.position.x); horizontalDrag(d.id) { to(it.position.x); it.consume() }; lastX(d.id)?.let { to(it) }
                    val want = x > .5f; if (want != now) go(want) else scope.launch { at.animateTo(if (now) 1f else 0f, move) }
                } finally { held = false }
            }
        }.droplet({ drop.value }, spot, track, thumb, { p, x, y -> below(p, x, y) }, Color.White, 0f, .45f)
            .ghost(if (wet) 0.dp else 14.dp, if (wet) 10.dp else 0.dp, busy) { a -> if (!inset) floor(kit, card, a, if (wet) 10.dp else 0.dp); track(this); if (wet) clearDrop(spot(this), drop.value, .45f) else thumb(this, 1f) })
    }
}
/** 旧画面里的水滴：只画个大概，它很快就淡掉了 */
private fun DrawScope.clearDrop(t: Rect, p: Float, grow: Float) { val a = p.coerceIn(0f, 1f); knob(t, 1 - a); if (a < .02f) return; val w = t.width * (1 + grow * p); val h = t.height * (1 + grow * p); pill(Color.White.copy(alpha = .35f * a), t.center.x - w / 2, t.center.y - h / 2, w, h); drawRoundRect(Color.White.copy(alpha = .7f * a), Offset(t.center.x - w / 2, t.center.y - h / 2), Size(w, h), CornerRadius(h / 2), androidx.compose.ui.graphics.drawscope.Stroke(density)) }

@Composable
fun WetSlide(title: String, range: IntRange, step: Int, value: Int, show: (Int) -> String, set: (Int) -> Unit) {
    val len = (range.last - range.first).toFloat(); val part = (value - range.first) / len; val at = remember { Animatable(part) }; val scope = rememberCoroutineScope(); val now by rememberUpdatedState(value); val go by rememberUpdatedState(set); var held by remember { mutableStateOf(false) }; var pulling by remember { mutableStateOf(false) }
    val p = pressed(held, true); val ink = MiuixTheme.colorScheme.primary; val dark = LocalPage.current?.kit?.dark == true; val off = if (dark) Color(0x33FFFFFF) else Color(0x24000000)
    // 自己拖的时候滑块跟手，别的地方改了数值才滑过去
    LaunchedEffect(part, pulling) { if (!pulling) { if (Motion.on) at.animateTo(part, spring(1f, 700f)) else at.snapTo(part) } }
    fun pick(f: Float) { val n = (f.coerceIn(0f, 1f) * len / step).roundToInt() * step + range.first; if (n != now) go(n.coerceIn(range)) }
    val spot: DrawScope.() -> Rect = { val w = TW.dp.toPx(); val h = TH.dp.toPx(); val x = at.value * (size.width - w); Rect(x, (size.height - h) / 2, x + w, (size.height + h) / 2) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text(title, Modifier.weight(1f), style = MiuixTheme.textStyles.headline1, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium); Text(show(value), Modifier.padding(end = 8.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, style = MiuixTheme.textStyles.body2) }
        Box(Modifier.fillMaxWidth().height(44.dp).semantics { contentDescription = title; stateDescription = show(value); progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat()); setProgress { go((((it - range.first) / step).roundToInt() * step + range.first).coerceIn(range)); true } }.pointerInput(range, step) {
            val w = TW.dp.toPx()
            awaitEachGesture {
                val d = awaitFirstDown(requireUnconsumed = false); val run = size.width - w; if (run <= 0) return@awaitEachGesture; val on = abs(d.position.x - w / 2 - at.value * run) < w; if (on) held = true
                try {
                    val f = awaitHorizontalTouchSlopOrCancellation(d.id) { c, _ -> c.consume() }
                    if (f == null) { val c = currentEvent.changes.find { it.id == d.id }; if (c != null && c.changedToUp() && c.position.y in 0f..size.height.toFloat()) { c.consume(); pick((c.position.x - w / 2) / run) }; return@awaitEachGesture }
                    held = true; pulling = true; val gap = if (on) at.value * run - d.position.x else -w / 2
                    fun to(x: Float) { val v = ((x + gap) / run).coerceIn(0f, 1f); scope.launch { at.snapTo(v) }; pick(v) }
                    to(f.position.x); horizontalDrag(d.id) { to(it.position.x); it.consume() }; lastX(d.id)?.let { to(it) }
                } finally { held = false; pulling = false }
            }
        }.droplet({ p.value }, spot, { val h = 6.dp.toPx(); val t = (size.height - h) / 2; pill(off, 0f, t, size.width, h); val b = spot(this); pill(ink, 0f, t, b.center.x.coerceAtLeast(h), h) }, { left -> knob(spot(this), left) }, { page, x, y -> below(page, x, y) }, Color.White, 0f, .45f))
    }
}
