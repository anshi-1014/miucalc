package io.github.anshi1014.miuicalc

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** 历史记录：左滑删除，右滑置顶，删错了几秒内可以撤销 */
@Composable
fun History(b: Board, clear: () -> Unit, close: () -> Unit) {
    val s = b.s; val w = minOf(b.W, 640f) - 72; val eq = remember { Node(T.VAR, "=") }; val list = s.shownPast
    DisposableEffect(Unit) { onDispose { s.forget() } }; LaunchedEffect(s.gone) { if (s.gone > 0) { delay(8000); s.forget() } }
    if (list.isNotEmpty()) Panel(Modifier.fillMaxWidth().then(if (Motion.on) Modifier.animateContentSize(spring(1f, 500f)) else Modifier)) {
        LazyColumn(Modifier.heightIn(max = (b.H * .5f).dp)) {
            items(list.size, { list[it].id }) { i ->
                val h = list[i]
                Column(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) {
                    Swipe(b, h.pin, { s.pin(h.id) }, { s.remove(h.id) }) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                            if (h.pin) Icon(Icons.Pin, tr("已置顶", "Pinned"), Modifier.align(Alignment.CenterStart).size(17.dp), MiuixTheme.colorScheme.primary)
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                                val room = if (h.pin) w - 26 else w
                                Box(Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) { s.load(h.c); close() }, contentAlignment = Alignment.CenterEnd) { MathImage(b, h.c, 19f, room, .7f) }
                                Box(Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) { s.insert(h.r); close() }, contentAlignment = Alignment.CenterEnd) { MathImage(b, remember(h) { listOf(eq) + h.r }, 27f, room) }
                            }
                        }
                    }
                    if (i < list.size - 1) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
    AnimatedContent(s.gone, Modifier.fillMaxWidth().heightIn(min = 64.dp), { fadeIn() togetherWith fadeOut() }, Alignment.Center, label = "undo") { n ->
        if (n > 0) Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xF2333336)).semantics { liveRegion = LiveRegionMode.Polite }.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("已删除 $n 条记录", if (n == 1) "Deleted 1 entry" else "Deleted $n entries"), Modifier.weight(1f), color = Color.White, fontSize = 15.sp)
            Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { b.haptic(); s.restore() }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) { Text(tr("撤销", "Undo"), color = Color(0xFFFFB27A), fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        } else if (list.isEmpty()) Note(tr("还没有记录。按 = 算完的算式会留在这里。", "Nothing here yet. Press = and your calculation is kept here."))
        else Note(tr("点算式重新编辑，点结果填进算式。左滑删除，右滑置顶。", "Tap a calculation to edit it, or a result to use it. Swipe left to delete, right to pin."))
    }
    if (list.any { !it.pin }) TextButton(tr("清空记录", "Clear history"), clear, Modifier.fillMaxWidth())
}

/** 清空前先问一次。取消和清空都回到历史记录，点旁边或按返回等于取消 */
@Composable
fun ClearHistory(s: CalcState, back: () -> Unit) {
    val n = s.past.count { !it.pin }; val p = s.past.size - n; val red = MiuixTheme.colorScheme.error
    Note(tr("会删除 $n 条记录" + (if (p > 0) "，置顶的 $p 条会保留。" else "。"), (if (n == 1) "This deletes 1 entry." else "This deletes $n entries.") + if (p > 0) " Pinned entries are kept ($p)." else ""))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(tr("取消", "Cancel"), back, Modifier.weight(1f))
        TextButton(tr("清空", "Clear"), { s.clearPast(); back() }, Modifier.weight(1f), colors = ButtonDefaults.textButtonColors(color = red, textColor = Color.White))
    }
}

/** 一行跟着手指左右走，露出来的地方才上色；拉得够远或甩得够快就算数 */
@Composable
private fun Swipe(b: Board, pinned: Boolean, onPin: () -> Unit, onDelete: () -> Unit, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope(); val den = LocalDensity.current; var x by remember { mutableFloatStateOf(0f) }; var w by remember { mutableIntStateOf(1) }; var job by remember { androidx.compose.runtime.mutableStateOf<Job?>(null) }
    val far = with(den) { min(w * .32f, 116.dp.toPx()) }; val pin by rememberUpdatedState(onPin); val drop by rememberUpdatedState(onDelete); var armed by remember { androidx.compose.runtime.mutableStateOf(false) }
    val trash = rememberVectorPainter(Icons.Trash); val mark = rememberVectorPainter(if (pinned) Icons.Unpin else Icons.Pin); val red = MiuixTheme.colorScheme.error; val blue = MiuixTheme.colorScheme.primary
    val del = tr("删除", "Delete"); val top = if (pinned) tr("取消置顶", "Unpin") else tr("置顶", "Pin")
    fun go(to: Float, v: Float, then: () -> Unit = {}) { job?.cancel(); job = scope.launch { if (Motion.on) animate(x, to, v, spring(if (to == 0f) .8f else 1f, 500f * Motion.speed * Motion.speed)) { q, _ -> x = q } else x = to; then() } }
    Box(
        Modifier.fillMaxWidth().onSizeChanged { w = it.width }.clipToBounds().semantics { customActions = listOf(CustomAccessibilityAction(top) { pin(); true }, CustomAccessibilityAction(del) { drop(); true }) }
            .draggable(rememberDraggableState { d -> val n = x + d; x = if (n > far * 1.3f) x + d * .25f else n; val on = abs(x) > far; if (on != armed) { armed = on; b.haptic() } }, Orientation.Horizontal, onDragStarted = { job?.cancel(); armed = abs(x) > far }, onDragStopped = { v ->
                val fast = with(den) { 700.dp.toPx() }
                if (x < 0 && (x < -far && v < fast || v < -fast)) go(-w.toFloat(), v.coerceAtMost(0f)) { drop() } else { val yes = x > 0 && (x > far && v > -fast || v > fast); go(0f, 0f); if (yes) { b.haptic(); pin() } }
                armed = false
            })
            .drawBehind {
                if (x == 0f) return@drawBehind; val left = x < 0; val n = abs(x); val from = if (left) size.width - n else 0f; val on = (n / far).coerceIn(0f, 1f); val z = 22.dp.toPx() * (.6f + .4f * on)
                drawRect(if (left) red else blue, Offset(from, 0f), Size(n, size.height), alpha = .55f + .45f * on)
                clipRect(from, 0f, from + n, size.height) { translate(if (left) size.width - min(n, far) / 2 - z / 2 else min(n, far) / 2 - z / 2, size.height / 2 - z / 2) { with(if (left) trash else mark) { draw(Size(z, z), on, ColorFilter.tint(Color.White)) } } }
            },
    ) { Box(Modifier.offset { IntOffset(x.roundToInt(), 0) }.graphicsLayer {}) { content() } }
}
