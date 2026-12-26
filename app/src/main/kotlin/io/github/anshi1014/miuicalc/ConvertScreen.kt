package io.github.anshi1014.miuicalc

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val weekZh = "日一二三四五六"
private val weekEn = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val monthEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private fun Day.text(zh: Boolean) = if (zh) "$y 年 $m 月 $d 日" else "$d ${monthEn[m - 1]} $y"
private fun Day.weekText(zh: Boolean) = if (zh) "星期${weekZh[week]}" else weekEn[week]
/** 矮屏幕把每行和键盘收紧一点，让结果露出来 */
private val Board.short get() = H - insTop - insBottom < 700
private fun Look.family() = when (font) { "serif" -> FontFamily.Serif; "mono" -> FontFamily.Monospace; else -> FontFamily.Default }

/** 顶部的“计算 | 换算”。滑块位置跟着弹簧走，途中再点也接得上 */
@Composable
fun ModeSwitch(b: Board, dark: Boolean, width: Dp) {
    val glass = LocalPage.current != null
    val track = if (glass) (if (dark) Color(0x0DFFFFFF) else Color(0x0F000000)) else if (dark) Color(0xFF1F1F21) else Color(0xFFE8E8EA); val thumb = if (glass) (if (dark) Color(0x38FFFFFF) else Color(0xE6FFFFFF)) else if (dark) Color(0xFF3D3D40) else Color.White
    val wet = LocalPage.current?.kit?.wet != null; var held by remember { mutableStateOf(false) }; val gliding by remember(b) { androidx.compose.runtime.derivedStateOf { b.flow; kotlin.math.abs(b.conv.v - b.conv.t) > .03f } }; val press = pressed(held || wet && gliding, wet)
    val spot: androidx.compose.ui.graphics.drawscope.DrawScope.() -> androidx.compose.ui.geometry.Rect = { b.flow; val p = 3.dp.toPx(); val w = (size.width - 2 * p) / 2; val x = p + b.conv.v.coerceIn(-.04f, 1.04f) * w; androidx.compose.ui.geometry.Rect(x, p, x + w, size.height - p) }
    Row(Modifier.width(width).height(36.dp).pane(Pane.PILL, pct = 100).pointerInput(b) {
        segmentTouch(2, 3.dp.toPx(), { b.conv.v }, { b.haptic() }, { b.dragConv(it) }, { i, v -> if ((i == 1) != b.convOn) b.haptic(); b.showConv(i == 1, v) }, { held = it }) { b.haptic(); b.showConv(it == 1) }
    }.droplet({ press.value }, spot, { drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2)) }, { left ->
        val t = spot(this); val q = if (wet) 0f else press.value; val sx = Press.SIDE.dp.toPx() / 2 * q; val sy = t.height * Press.THUMB / 2 * q; drawRoundRect(thumb.copy(alpha = thumb.alpha * left), Offset(t.left + sx, t.top + sy), Size(t.width - 2 * sx, t.height - 2 * sy), CornerRadius(t.height / 2 - sy))
    }, { page, x, y -> page.kit?.draw(drawContext.canvas.nativeCanvas, Pane.PILL, x, y, size.width, size.height, size.height / 2) }, thumb, .2f)) {
        for ((i, t) in listOf(tr("计算", "Calculate"), tr("换算", "Convert")).withIndex()) {
            val on = b.convNear == (i == 1)
            Box(Modifier.weight(1f).fillMaxHeight().semantics { role = Role.Tab; selected = b.convOn == (i == 1); onClick { b.showConv(i == 1); true } }.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                Text(t, color = if (on) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary, autoSize = TextAutoSize.StepBased(9.sp, 14.sp, .5.sp), fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun pressScale(on: Boolean, low: Float, look: Look): Float {
    val v by animateFloatAsState(if (on && look.anim) low else 1f, if (look.anim) spring(1 - look.bounce / 100f, 1100f * look.speed / 100f * look.speed / 100f) else snap(), label = "press"); return v
}

/** 长按多久进入自定义 */
private const val HOLD = 800L

/** 换算首页。每个图标自己算位置，换位和隐藏时用弹簧滑过去 */
@Composable
fun ConvertHome(b: Board) {
    val c = b.s.conv; val edit = c.editing; val l = b.s.look; val frame = c.frameNow; val scope = rememberCoroutineScope()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val sh = shapeNow(); val n = if (sh.wide) 5 else 3
    Box(Modifier.fillMaxSize().sides().statusBarsPadding().padding(top = if (sh.low) 54.dp else 56.dp), contentAlignment = Alignment.TopCenter) { BoxWithConstraints(Modifier.widthIn(max = 960.dp).fillMaxSize()) {
        val h = if (sh.wide) ((maxHeight - nav - 20.dp) / 3).coerceIn(80.dp, 132.dp) else ((maxHeight - nav - 24.dp) / 5).coerceIn(92.dp, 118.dp); val w = (maxWidth - 24.dp) / n; val rows = (c.order.size + n - 1) / n; val low = (c.hidden.size + n - 1) / n; val head = 52.dp
        // 图标占几行，整块的底和下面的选项就跟到哪里
        val sp: AnimationSpec<Dp> = if (l.anim) spring(1 - l.bounce / 100f, 360f * l.speed / 100f * l.speed / 100f) else snap()
        val grid by animateDpAsState(h * rows, sp, label = "grid"); var barH by remember { mutableStateOf(if (frame == 0) 104.dp else 178.dp) }; val bar by animateDpAsState(barH, sp, label = "bar"); val gap = 12.dp; val d = LocalDensity.current
        val fade by animateFloatAsState(if (edit) 1f else 0f, if (l.anim) spring(1f, 500f) else snap(), label = "edit"); val open = edit || fade > .01f
        val scroll = rememberScrollState(); var busy by remember { mutableStateOf(false) }; var seen by remember { mutableStateOf(false) }
        // 矮屏幕看不到图标下面的外框选项，进入自定义、手指放开后就往上推一点，露出来
        LaunchedEffect(edit, busy) {
            if (!edit) { seen = false; scroll.animateScrollTo(0) } else if (!busy && !seen) { seen = true; delay(300); val over = h * rows + gap + 24.dp - (maxHeight - nav); val all = over + barH; scroll.animateScrollTo(with(d) { (if (all > h) minOf(all, maxOf(over + 104.dp, h)) else all).coerceAtLeast(0.dp).roundToPx() }) }
        }
        val morph = rememberMorph(frame, Tool.all.size, n, maxOf(1, rows)) { IntArray(Tool.all.size) { c.order.indexOf(Tool.all[it].id) } }
        Box(Modifier.fillMaxSize().verticalScroll(scroll).pointerInput(Unit) {
            // 按住图标之间的空白处也可以进入自定义
            awaitEachGesture { val d = awaitFirstDown(); if (c.editing) return@awaitEachGesture; if (holds(d, HOLD) == null) { b.thud(); c.edit(true); if (currentEvent.changes.any { it.pressed }) do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed }) } }
        }.padding(horizontal = 12.dp, vertical = if (sh.low) 6.dp else 12.dp).padding(bottom = nav)) {
            Box(Modifier.fillMaxWidth().height(if (open) h * rows + gap + bar + head + h * maxOf(1, low) else h * rows)) {
                val slab by remember(morph) { androidx.compose.runtime.derivedStateOf { morph.tick; morph.whole > .5f && morph.shown > .004f } }
                if (slab) Spacer(Modifier.fillMaxWidth().graphicsLayer { morph.tick; val e = morph.shown.coerceIn(0f, 1f); alpha = morph.panel * e; val z = .95f + .05f * morph.shown; scaleX = z; scaleY = z; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }.layout { m, k -> val y = grid.roundToPx().coerceAtLeast(0); val p = m.measure(k.copy(minHeight = y, maxHeight = y)); layout(p.width, y) { p.place(0, 0) } }.card(80.dp * (c.corner(2) / 100f)))
                if (open) {
                    Box(Modifier.offset { IntOffset(0, (grid + gap).roundToPx()) }.fillMaxWidth().onSizeChanged { barH = with(d) { it.height.toDp() } }.graphicsLayer { alpha = fade }) { Frames(b, Modifier.fillMaxWidth()) }
                    Text(if (c.hidden.isEmpty()) tr("点上面的图标，就会收到这里", "Tap an icon above to hide it here") else tr("已隐藏，点一下放回去", "Hidden. Tap to put back"), Modifier.offset { IntOffset(0, (grid + gap + bar).roundToPx()) }.graphicsLayer { alpha = fade }.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 16.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp)
                }
                for (t in Tool.all) key(t.id) {
                    val i = c.order.indexOf(t.id); val gone = i < 0
                    if (!gone || open) { val k = if (gone) c.hidden.indexOf(t.id).coerceAtLeast(0) else i; Tile(b, t, gone, frame, morph, w * n, { grid }, n, w, h, w * (k % n), h * (k / n) + if (gone) h * rows + gap + barH + head else 0.dp, scope, { fade }) { busy = it } }
                }
            }
        }
    } }
}

/** 图标外框的设定，放在图标下面，出现时才不会把图标推走 */
@Composable
private fun Frames(b: Board, modifier: Modifier) {
    val c = b.s.conv; val f = c.frameNow
    Panel(modifier) {
        Text(tr("图标外框", "Icon frame"), Modifier.padding(start = 16.dp, top = 14.dp), fontWeight = FontWeight.Medium)
        Segment(b, listOf(tr("无框", "None"), tr("有框", "Framed"), tr("整块", "One panel")), f, Modifier.fillMaxWidth().padding(12.dp)) { c.frame = it; b.s.save() }
        // 收起来的途中还是显示刚才那一种的圆角
        val kept = remember { intArrayOf(maxOf(1, f)) }; if (f > 0) kept[0] = f; val k = kept[0]
        Fold(f > 0) { Slide(tr("圆角", "Corner radius"), 0..100, 2, c.corner(k), { "$it%" }) { if (c.frameNow == k) { c.round[k] = it; b.s.save() } } }
    }
}

/** 一块底：有壁纸时是模糊或玻璃，没有壁纸就是卡片的颜色 */
@Composable
private fun Modifier.card(r: Dp, tile: Boolean = false): Modifier {
    val p = LocalPage.current; val flat = p?.kit?.flat == true; val c = MiuixTheme.colorScheme.surfaceContainer
    return if (p == null) drawBehind { drawRoundRect(c, cornerRadius = CornerRadius(min(r.toPx(), size.minDimension / 2))) } else pane(if (tile && !flat) Pane.KEY else Pane.CARD, r)
}

/** 按住不动 ms 毫秒就返回 null（画面慢的时候可能已经放手了，用 pressed 再看一次）；中途放手返回 true，手指移开或被别的手势拿走返回 false */
private suspend fun AwaitPointerEventScope.holds(d: PointerInputChange, ms: Long): Boolean? {
    val slop = viewConfiguration.touchSlop
    return withTimeoutOrNull(ms) {
        var r: Boolean? = null
        while (r == null) { val c = awaitPointerEvent().changes.find { it.id == d.id }; r = if (c == null || c.isConsumed || (c.position - d.position).getDistance() > slop) false else if (!c.pressed) { if (c.uptimeMillis - d.uptimeMillis >= ms) return@withTimeoutOrNull null; true } else null }
        r
    }
}

@Composable
private fun Tile(b: Board, t: Tool, gone: Boolean, frame: Int, morph: Morph, all: Dp, tall: () -> Dp, n: Int, w: Dp, h: Dp, x: Dp, y: Dp, scope: CoroutineScope, fade: () -> Float, busy: (Boolean) -> Unit) {
    val glass = LocalPage.current != null
    val c = b.s.conv; val l = b.s.look; val edit = c.editing; val d = LocalDensity.current
    val tx = with(d) { x.toPx() }; val ty = with(d) { y.toPx() }; val wp by rememberUpdatedState(with(d) { w.toPx() }); val hp by rememberUpdatedState(with(d) { h.toPx() }); val cols by rememberUpdatedState(n)
    val ax = remember { Animatable(tx) }; val ay = remember { Animatable(ty) }; var held by remember { mutableStateOf(false) }; var down by remember { mutableStateOf(false) }
    val sp: AnimationSpec<Float> = if (l.anim) spring<Float>(1 - l.bounce / 100f, 360f * l.speed / 100f * l.speed / 100f) else snap()
    LaunchedEffect(tx, ty, held) { if (!held) { launch { ax.animateTo(tx, sp) }; ay.animateTo(ty, sp) } }
    // 有框才倾斜，朝手指按的角；其他是普通的下沉
    val tilts = frame == 1; val on = down && !held; var corner by remember { mutableStateOf(Offset.Zero) }; val k = pressScale(on && !tilts, .92f, l); val grow = pressScale(held, 1.12f, l)
    val soft: AnimationSpec<Float> = if (l.anim) spring(.6f, 400f * l.speed / 100f * l.speed / 100f) else snap(); val lean = on && tilts && l.anim
    val rx by animateFloatAsState(if (lean) -corner.y * TILT else 0f, soft, label = "rx"); val ry by animateFloatAsState(if (lean) corner.x * TILT else 0f, soft, label = "ry")
    val name = tr(t.zh, t.en); val act = if (!edit) null else if (gone) tr("放回去", "put back") else tr("隐藏", "hide"); val fwd = tr("往前移", "Move earlier"); val bwd = tr("往后移", "Move later"); val hold = tr("自定义排布", "Customise layout")
    val click by rememberUpdatedState({ b.haptic(); if (edit) c.toggle(t.id) else { c.open(t.id); b.showTool(true) } }); val away by rememberUpdatedState(gone)
    val r = min((w - 8.dp).value, (h - 8.dp).value).dp / 2 * (c.corner(1) / 100f)
    Box(
        Modifier.zIndex(if (held) 1f else 0f).offset { IntOffset(ax.value.roundToInt(), ay.value.roundToInt()) }.size(w, h)
            .pointerInput(t.id) {
                awaitEachGesture {
                    val f = awaitFirstDown(); f.consume(); corner = Offset(if (f.position.x < size.width / 2f) -1f else 1f, if (f.position.y < size.height / 2f) -1f else 1f); down = true
                    try {
                        val up = holds(f, if (c.editing) 300L else HOLD); if (up == true) { currentEvent.changes.forEach { it.consume() }; click() }; if (up != null || away) return@awaitEachGesture
                        // 长按 0.8 秒进入自定义；手指不用放开，直接拖这个图标
                        b.thud(); if (!c.editing) c.edit(true); if (currentEvent.changes.none { it.id == f.id && it.pressed }) { currentEvent.changes.forEach { it.consume() }; return@awaitEachGesture }; busy(true); var pos = Offset(ax.value, ay.value); held = true
                        while (true) {
                            val e = awaitPointerEvent(); val p = e.changes.find { it.id == f.id } ?: break; p.consume(); if (!p.pressed) break
                            // 位置是相对图标自己的，图标一直在动，所以用这一次和上一次的差
                            val m = p.position - p.previousPosition; if (m == Offset.Zero) continue; pos += m; val to = pos; scope.launch { ax.snapTo(to.x) }; scope.launch { ay.snapTo(to.y) }
                            val col = ((pos.x + wp / 2) / wp).toInt().coerceIn(0, cols - 1); val row = ((pos.y + hp / 2) / hp).toInt().coerceAtLeast(0); val j = min(row * cols + col, c.order.size - 1)
                            if (j != c.order.indexOf(t.id)) { c.move(t.id, j); b.haptic() }
                        }
                    } finally { down = false; if (held) { held = false; busy(false); b.s.save() } }
                }
            }.padding(4.dp).spot(if (frame == 1) r else 22.dp)
            .graphicsLayer {
                val z = k * grow; scaleX = z; scaleY = z; alpha = if (gone) .55f * fade() else 1f; val ratio = maxOf(1f, maxOf(size.width, size.height) / 160.dp.toPx()); val s = 2 / (1 + ratio)
                rotationX = rx * s; rotationY = ry * s; cameraDistance = 12 * density * ratio; val o = if (tilts) .5f * (1 - ((grow - 1) / .12f).coerceIn(0f, 1f)) else 0f; transformOrigin = TransformOrigin(.5f - corner.x * o, .5f - corner.y * o)
            }
            .then(if (held && !glass && frame != 1) Modifier.clip(RoundedCornerShape(22.dp)).background(MiuixTheme.colorScheme.surfaceContainerHigh) else Modifier)
            .semantics(mergeDescendants = true) {
                role = Role.Button; onClick(act) { click(); true }; if (!edit) onLongClick(hold) { c.edit(true); true }
                if (edit && !gone) customActions = listOf(CustomAccessibilityAction(fwd) { c.move(t.id, c.order.indexOf(t.id) - 1); true }, CustomAccessibilityAction(bwd) { c.move(t.id, c.order.indexOf(t.id) + 1); true })
            },
        contentAlignment = Alignment.Center,
    ) {
        TileBack(morph, Tool.all.indexOf(t), gone, { min(w.value - 8, h.value - 8) / 2 * d.density * (c.corner(1) / 100f) }, Modifier.matchParentSize()) {
            with(d) { val o = 4.dp.toPx(); androidx.compose.ui.geometry.Rect(Offset(-ax.value - o, -ay.value - o), androidx.compose.ui.geometry.Size(all.toPx(), tall().toPx())) to 80.dp.toPx() * (c.corner(2) / 100f) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(t.icon, null, Modifier.size(30.dp), MiuixTheme.colorScheme.onSurface)
            Text(name, Modifier.padding(top = 9.dp), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (edit) { val bg = if (gone) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary; val fg = if (gone) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.surface
            Spacer(Modifier.align(Alignment.Center).offset(24.dp, (-32).dp).size(18.dp).drawBehind {
                val r = size.width / 2; val a = r * .46f; val s = 1.8.dp.toPx(); drawCircle(bg); drawLine(fg, Offset(r - a, r), Offset(r + a, r), s, StrokeCap.Round); if (gone) drawLine(fg, Offset(r, r - a), Offset(r, r + a), s, StrokeCap.Round)
            }) }
    }
}
private const val TILT = 7f

/** 一个换算工具：标题、内容、键盘 */
@Composable
fun ToolScreen(b: Board, pal: Palette, onUnit: (Int) -> Unit, onDate: (Int) -> Unit) {
    val c = b.s.conv; val t = Tool.of(c.tool); val back = tr("返回", "Back")
    val sh = shapeNow(); val keys = c.tool != "date" || c.modeOf() == 1; val cap by animateDpAsState(if (keys) 1080.dp else 760.dp, glide(), label = "cap"); val hex = if (c.tool == "radix") 46.dp else 0.dp
    val title: @Composable () -> Unit = {
        Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp)) {
            IconButton({ b.showTool(false) }, Modifier.align(Alignment.CenterStart), minHeight = 46.dp, minWidth = 46.dp) { Icon(Icons.Back(), back, Modifier.size(25.dp)) }
            Text(tr(t.zh, t.en), Modifier.align(Alignment.Center), fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
    }
    val body: @Composable (Modifier) -> Unit = { m ->
        Pull(b, m) { val roll = rememberScrollState(); Column(Modifier.fillMaxSize().then(if (keys || sh.side) Modifier.seam { roll.maxValue - roll.value } else Modifier).verticalScroll(roll).padding(horizontal = 12.dp).padding(bottom = if (sh.side) 10.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(if (b.short) 8.dp else 10.dp)) {
            when (c.tool) { "radix" -> RadixBody(b); "date" -> DateBody(b, onDate); in Tools.all -> FormBody(b); "money" -> MoneyBody(b, onUnit); else -> Units.of(c.tool)?.let { UnitBody(b, it, onUnit) } }
        } }
    }
    Box(Modifier.fillMaxSize().pointerInput(Unit) {}.sides().statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.TopCenter) {
        // 横放：左边内容，右边键盘；直放：键盘在下面
        if (sh.side) BoxWithConstraints(Modifier.widthIn(max = cap).fillMaxSize()) {
            val full = maxHeight; val kw = min((maxWidth * .46f).value, 440f).dp
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxHeight()) { title(); body(Modifier.weight(1f).fillMaxWidth()) }
                AnimatedVisibility(keys, enter = expandHorizontally(glide(), Alignment.Start) + fadeIn(glide()), exit = shrinkHorizontally(glide(), Alignment.Start) + fadeOut(glide())) { Column(Modifier.width(kw)) { val top = if (sh.low) 12.dp else 56.dp; Spacer(Modifier.height(top)); Pad(b, pal, if (sh.low) full - top else (full - top).coerceAtMost(430.dp * b.s.look.size / 100f + hex)) } }
            }
        } else Column(Modifier.widthIn(max = 760.dp).fillMaxSize()) {
            title()
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val full = maxHeight; val pad = (full * (if (b.short) .42f else .46f) * b.s.look.size / 100f).coerceIn(full * .36f, maxOf(full * .36f, if (sh.wide) 430.dp else 340.dp)) + hex
                Column(Modifier.fillMaxSize()) { body(Modifier.weight(1f).fillMaxWidth()); AnimatedVisibility(keys, enter = expandVertically(glide(), Alignment.Top), exit = shrinkVertically(glide(), Alignment.Top)) { Column { Spacer(Modifier.height(8.dp)); Pad(b, pal, pad) } } }
            }
        }
    }
}

/** 切换两种算法时的速度 */
private fun <T> glide(): androidx.compose.animation.core.FiniteAnimationSpec<T> = if (Motion.on) tween((380 / Motion.speed.coerceAtLeast(.2f)).toInt(), easing = CubicBezierEasing(.25f, .8f, .25f, 1f)) else snap()
/** 内容跟着上面的滑块往同一个方向滑过去 */
@Composable
private fun Turn(b: Board, mode: Int, content: @Composable (Int) -> Unit) = AnimatedContent(mode, Modifier.fillMaxWidth(), transitionSpec = {
    // 左右各多走 12dp，把两边的留白也算进去
    val k = if (targetState > initialState) 1 else -1; slideInHorizontally(glide()) { k * it * 107 / 100 } + fadeIn(glide(), .35f) togetherWith slideOutHorizontally(glide()) { -k * it * 107 / 100 } + fadeOut(glide(), .35f) using SizeTransform(clip = false) { _, _ -> glide() }
}, label = "mode") { m -> Column(verticalArrangement = Arrangement.spacedBy(if (b.short) 8.dp else 10.dp)) { content(m) } }

@Composable
private fun Modes(b: Board, names: List<String>) = Segment(b, names, b.s.conv.modeOf(), Modifier.fillMaxWidth().pane(Pane.PILL, 13.dp), wall = true) { b.s.conv.setMode(it) }

@Composable
private fun Hint(t: String, color: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary) = Text(t, Modifier.fillMaxWidth().padding(horizontal = 8.dp), color = color, fontSize = 13.sp, textAlign = TextAlign.Center)

/** 会自动缩小的数字；长按复制 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Num(b: Board, t: String, on: Boolean, big: Float, modifier: Modifier, pick: (() -> Unit)? = null) {
    val l = b.s.look; val copy = tr("复制", "Copy")
    val touch = if (pick != null) Modifier.clip(RoundedCornerShape(12.dp)).combinedClickable(onLongClickLabel = copy, onLongClick = { b.haptic(); b.copy(t.replace('−', '-')) }, onClick = pick) else Modifier.clip(RoundedCornerShape(12.dp)).combinedClickable(onLongClickLabel = copy, onLongClick = { b.haptic(); b.copy(t.replace('−', '-')) }, onClick = {})
    Box(modifier.then(touch).padding(horizontal = 6.dp), contentAlignment = Alignment.CenterEnd) {
        Text(t, color = if (on) vivid() else MiuixTheme.colorScheme.onSurface, autoSize = TextAutoSize.StepBased(10.sp, big.sp, 1.sp), fontFamily = l.family(), fontWeight = FontWeight(l.wt), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun UnitBody(b: Board, m: Measurement, onUnit: (Int) -> Unit) {
    val c = b.s.conv; val bad = c.valueIn(m, m.units[0]) == null
    Panel(Modifier.fillMaxWidth()) {
        for (side in 0..1) {
            val u = c.units(m, side); val on = side == c.act(m.id); val name = tr(u.zh, u.en); val pickUnit = tr("换单位", "change unit")
            Row(Modifier.fillMaxWidth().height(88.dp).padding(start = 8.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(.42f).clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = pickUnit, role = Role.Button) { onUnit(side) }.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f, false)) { Text(name, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis); if (u.sym != name) Text(u.sym, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 13.sp, maxLines = 1) }
                    Icon(Icons.UpDown, null, Modifier.padding(start = 6.dp).size(width = 10.dp, height = 16.dp), MiuixTheme.colorScheme.onSurfaceVariantActions)
                }
                Num(b, c.shown(m, side), on, 34f, Modifier.weight(.58f).fillMaxHeight().semantics { selected = on }) { c.choose(m, side) }
            }
            if (side == 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        }
    }
    val a = c.units(m, 0); val z = c.units(m, 1)
    if (bad) Hint(tr("不能低于绝对零度（−273.15 °C）", "Can't go below absolute zero (−273.15 °C)"), MiuixTheme.colorScheme.error)
    else if (!m.neg) Hint("1 ${tr(a.zh, a.sym)} = ${Fmt.num(Units.convert(Q.of(1), a, z), b.s.rules.sep)} ${tr(z.zh, z.sym)}")
}

/** 汇率：进来就更新；没网就用上次的，并说明是哪一天的。勾选的货币同时显示，点哪一行就用哪一种来输入 */
@Composable
private fun MoneyBody(b: Board, onUnit: (Int) -> Unit) {
    val c = b.s.conv; val r = c.rates; val ver = version(LocalContext.current); val scope = rememberCoroutineScope(); LaunchedEffect(Unit) { c.refresh(ver) }
    val again = { scope.launch { c.refresh(ver, true) }; Unit }
    if (r == null) return Panel(Modifier.fillMaxWidth(), PaddingValues(20.dp)) {
        Text(if (c.busy || !c.offline) tr("正在拿最新汇率…", "Getting the latest rates…") else tr("还没有汇率。连上网络后再试一次。", "No rates yet. Connect to the internet and try again."), Modifier.fillMaxWidth(), fontSize = 15.sp, textAlign = TextAlign.Center)
        if (c.offline && !c.busy) TextButton(tr("再试一次", "Try again"), again, Modifier.fillMaxWidth().padding(top = 14.dp), colors = ButtonDefaults.textButtonColorsPrimary())
    }
    val m = r.m; val list = c.cashNow(m); val at = c.act(m.id).coerceIn(list.indices); val main = m.unit(list[at])!!
    Panel(Modifier.fillMaxWidth()) {
        list.forEachIndexed { i, code -> key(code) {
            val u = m.unit(code)!!; val on = i == at; val ink = vivid()
            Row(Modifier.fillMaxWidth().height(if (b.short) 52.dp else 62.dp).clickable(role = Role.RadioButton) { b.haptic(); c.choose(m, i) }.semantics { selected = on }.padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(.46f)) {
                    Text(tr(u.zh, u.en), color = if (on) ink else MiuixTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (on) u.sym else "1 ${u.sym} = ${Fmt.sig(Units.convert(Q.of(1), u, main), 5, b.s.rules.sep)} ${main.sym}", color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Num(b, c.shown(m, i), on, 27f, Modifier.weight(.54f).fillMaxHeight()) { b.haptic(); c.choose(m, i) }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        } }
        Row(Modifier.fillMaxWidth().height(46.dp).clickable(role = Role.Button) { onUnit(at) }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Plus, null, Modifier.size(18.dp), vivid()); Text(tr("选择货币", "Choose currencies"), Modifier.padding(start = 10.dp), color = vivid(), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
    val day = list.mapNotNull { r.date[it] }.minOrNull() ?: ""
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = tr("更新汇率", "Update rates"), role = Role.Button, onClick = again).padding(vertical = 4.dp)) {
        Hint(if (c.busy) tr("正在更新…", "Updating…") else if (c.offline) tr("没连上网，用的是 $day 的汇率。下拉再试", "Offline. Using rates from $day. Pull down to try again") else tr("$day 的汇率，下拉可以更新", "Rates from $day. Pull down to update"))
    }
    Hint(tr("这是参考汇率，银行和换钱店的价钱会不一样。", "These are reference rates. Banks and money changers will differ."))
}

/** 汇率页可以下拉更新，其他工具照旧 */
@Composable
private fun Pull(b: Board, modifier: Modifier, content: @Composable () -> Unit) {
    val c = b.s.conv; if (c.tool != "money" || c.rates == null) return Box(modifier) { content() }
    val ver = version(LocalContext.current); val scope = rememberCoroutineScope(); var busy by remember { mutableStateOf(false) }
    PullToRefresh(busy, { if (!busy) { busy = true; scope.launch { launch { delay(700) }; c.refresh(ver, true); b.haptic() }.invokeOnCompletion { busy = false } } }, modifier,
        refreshTexts = listOf(tr("下拉更新汇率", "Pull down to update"), tr("放手更新", "Release to update"), tr("正在更新…", "Updating…"), if (c.offline) tr("没连上网", "Offline") else tr("更新好了", "Updated")), color = MiuixTheme.colorScheme.primary) { content() }
}

@Composable
private fun RadixBody(b: Board) {
    val c = b.s.conv; val names = listOf(tr("二进制", "Binary") to "BIN", tr("八进制", "Octal") to "OCT", tr("十进制", "Decimal") to "DEC", tr("十六进制", "Hexadecimal") to "HEX")
    Panel(Modifier.fillMaxWidth()) {
        for ((i, r) in Radix.all.withIndex()) {
            val on = i == c.act(); val t = Radix.show(Radix.text(c.radix, r), r, b.s.rules.sep)
            Row(Modifier.fillMaxWidth().heightIn(min = if (b.short) 54.dp else 62.dp).clickable(role = Role.RadioButton) { c.pick(i) }.semantics { selected = on }.padding(horizontal = 16.dp, vertical = if (b.short) 4.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(92.dp)) { Text(names[i].first, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1); Text(names[i].second, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 12.sp) }
                Text(t, Modifier.weight(1f), color = if (on) vivid() else MiuixTheme.colorScheme.onSurface, fontSize = (if (t.length <= 14) 25 else if (t.length <= 26) 18 else 14).sp, fontFamily = b.s.look.family(), fontWeight = FontWeight(b.s.look.wt), textAlign = TextAlign.End)
            }
            if (i < 3) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun InRow(b: Board, name: String, value: String, unit: String, on: Boolean, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(if (b.short) 44.dp else 54.dp).clickable(role = Role.Button, onClick = click).semantics { selected = on }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(.45f), fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2)
        Box(Modifier.weight(.55f), contentAlignment = Alignment.CenterEnd) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value, Modifier.weight(1f, false), color = if (on) vivid() else MiuixTheme.colorScheme.onSurface, autoSize = TextAutoSize.StepBased(11.sp, 22.sp, 1.sp), fontFamily = b.s.look.family(), fontWeight = FontWeight(b.s.look.wt), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                if (unit.isNotEmpty()) Text(unit, Modifier.padding(start = 6.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun OutCard(b: Board, outs: List<Out>) = Panel(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(vertical = 6.dp)) {
        for (o in outs) { val name = tr(o.zh, o.en); if (name.isEmpty()) continue
            Row(Modifier.fillMaxWidth().height(if (o.big) (if (b.short) 48.dp else 56.dp) else if (b.short) 34.dp else 40.dp).padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(.42f), color = if (o.big) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = if (o.big) 15.sp else 14.sp, fontWeight = if (o.big) FontWeight.Medium else FontWeight.Normal, maxLines = 2)
                Num(b, tr(o.v, o.vEn), false, if (o.big) 30f else 17f, Modifier.weight(.58f).fillMaxHeight().then(if (o.big) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier))
            }
        }
    }
}

@Composable
private fun FormBody(b: Board) {
    val c = b.s.conv; val all = Tools.all[c.tool]!!; val sep = b.s.rules.sep
    if (all.size > 1) Modes(b, all.map { tr(it.zh, it.en) })
    Turn(b, c.modeOf()) { mode ->
    val f = c.form(mode); val now = mode == c.modeOf()
    Panel(Modifier.fillMaxWidth()) {
        f.fields.forEachIndexed { i, x -> InRow(b, tr(x.zh, x.en), Fmt.typed(c.raw(x), sep), tr(x.unit, x.unitEn), now && i == c.act()) { if (now) c.pick(i) }; if (i < f.fields.size - 1) HorizontalDivider(Modifier.padding(horizontal = 16.dp)) }
    }
    OutCard(b, c.outs(mode))
    if (f.noteZh.isNotEmpty()) Hint(tr(f.noteZh, f.noteEn))
    }
}

@Composable
private fun DateBody(b: Board, onDate: (Int) -> Unit) {
    val c = b.s.conv; val zh = LocalZh.current
    fun plural(n: Int, w: String) = "$n $w" + if (n == 1) "" else "s"
    Modes(b, listOf(tr("相差几天", "Days between"), tr("加减天数", "Add or subtract")))
    Turn(b, c.modeOf()) { mode -> val gap = mode == 0
    Panel(Modifier.fillMaxWidth()) {
        InRow(b, tr("开始日期", "Start date"), c.from.text(zh), c.from.weekText(zh), false) { onDate(0) }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        if (gap) InRow(b, tr("结束日期", "End date"), c.to.text(zh), c.to.weekText(zh), false) { onDate(1) }
        else InRow(b, tr("天数", "Days"), Fmt.typed(c.daysText(), b.s.rules.sep), tr("天", "days"), true) { c.pick(0) }
    }
    if (gap) {
        val lo = minOf(c.from, c.to); val hi = maxOf(c.from, c.to); val n = (hi.n - lo.n).toInt(); val (y, m, d) = Day.span(lo, hi); val shown = Fmt.group("$n", b.s.rules.sep)
        OutCard(b, listOfNotNull(
            Out("相差", "Difference", "$shown 天", if (n == 1) "1 day" else "$shown days", big = true),
            Out("也就是", "That's", listOfNotNull("$y 年".takeIf { y > 0 }, "$m 个月".takeIf { m > 0 }, "$d 天".takeIf { d > 0 }).joinToString(" "), listOfNotNull(plural(y, "year").takeIf { y > 0 }, plural(m, "month").takeIf { m > 0 }, plural(d, "day").takeIf { d > 0 }).joinToString(" ")).takeIf { n > 27 },
            Out("按周算", "In weeks", "${n / 7} 周" + if (n % 7 > 0) " ${n % 7} 天" else "", plural(n / 7, "week") + if (n % 7 > 0) " " + plural(n % 7, "day") else "").takeIf { n >= 7 },
        ))
        Hint(tr("开始那天不算在内。例如 1 号到 3 号相差 2 天。", "The start date isn't counted. For example, the 1st to the 3rd is 2 days."))
    } else {
        val r = c.target(); OutCard(b, listOf(Out("结果", "Result", r?.text(true) ?: "超出范围", r?.text(false) ?: "Out of range", big = true), Out("星期", "Day of the week", r?.weekText(true) ?: "—", r?.weekText(false) ?: "—")))
        Hint(tr("按 ± 可以往前推。", "Tap ± to count backwards."))
    }
    }
}

/* ---------- 键盘：和计算器用同一套键帽，外观设置会一起生效 ---------- */
@Composable
private fun Pad(b: Board, pal: Palette, height: Dp) {
    val c = b.s.conv; val hex = c.tool == "radix"; val r = if (hex) c.radixOf() else 10; val n = b.s.look.gap.dp; val single = c.tool == "date"
    val left = if (single || Units.of(c.tool)?.neg == true) "neg" else "00"; val unit = Units.of(c.tool) != null
    BoxWithConstraints(Modifier.fillMaxWidth().height(height).padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) {
        val w = (maxWidth - n * 3) / 4; val slim = if (hex) 38.dp else 0.dp; val h = (maxHeight - n * 3 - if (hex) slim + n else 0.dp) / 4
        Column(verticalArrangement = Arrangement.spacedBy(n)) {
            if (hex) Row(horizontalArrangement = Arrangement.spacedBy(n)) { for (k in "ABCDEF") PadKey(b, pal, "$k", Modifier.weight(1f).height(slim), r == 16) }
            Row(horizontalArrangement = Arrangement.spacedBy(n)) {
                Column(verticalArrangement = Arrangement.spacedBy(n)) {
                    for (row in listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf(left, "0", "dot"))) Row(horizontalArrangement = Arrangement.spacedBy(n)) {
                        for (k in row) PadKey(b, pal, k, Modifier.size(w, h), if (k == "dot") !hex && !single else !k[0].isDigit() || Radix.ok(k[0], r))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(n)) {
                    PadKey(b, pal, "del", Modifier.size(w, h)); PadKey(b, pal, "ac", Modifier.size(w, if (single) h * 3 + n * 2 else h)); if (!single) PadKey(b, pal, if (unit) "swap" else "next", Modifier.size(w, h * 2 + n))
                }
            }
        }
    }
}

@Composable
private fun PadKey(b: Board, pal: Palette, id: String, modifier: Modifier, on: Boolean = true) {
    val glass = LocalPage.current != null
    val k = Keys.get(id); val name = if (b.zh) k.zh else k.en; val path = remember { Path() }; val scope = rememberCoroutineScope(); val look = b.s.look
    val wet = LocalPage.current?.kit?.wet != null; val soak = LocalPage.current?.kit?.soaked == true; var down by remember { mutableStateOf(false) }; val sink = pressed(down, wet); val live by rememberUpdatedState(on); val drop = remember(sink) { Live(sink) }; drop.tint = pal.wash(id); drop.ta = pal.dye(id)
    val tap = { b.s.conv.press(if (id == "swap") "next" else id) }; val act by rememberUpdatedState(tap)
    Spacer(
        modifier.spot(pct = look.r).zIndex(if (wet && down) 1f else 0f).graphicsLayer { if (wet) { val z = swell(size.height / density, sink.value); scaleX = z; scaleY = z } else { scaleX = Press.wide(size.width / density, sink.value); scaleY = Press.tall(sink.value) }; alpha = if (on) 1f else .35f }
            .semantics { contentDescription = name; role = Role.Button; if (on) onClick { tap(); true } else disabled() }
            .pointerInput(id) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false); if (!live) return@awaitEachGesture; drop.x = first.position.x; drop.y = first.position.y
                    down = true; b.haptic(); var held = false; val job: Job? = if (id == "del") scope.launch { delay(420); while (true) { held = true; act(); delay(70) } } else null
                    try { val up = waitForUpOrCancellation(); if (up != null) { up.consume(); if (!held) act() } } finally { down = false; job?.cancel() }
                }
            }
            .pane(Pane.KEY, pct = look.r, live = drop)
            .drawBehind { val w = size.width / density; val h = min(size.height / density, w); val f = if (k.kind == Kind.FN) min(h * .43f, w * .3f).coerceIn(9f, 20f) else min(h * .46f, w * .4f).coerceIn(14f, 34f); keyCap(b.pen, look, pal, id, true, f, path, glow = if (down) 1f else 0f, glassy = glass && look.isGlass, round = glass, wet = soak, drip = wet) },
    )
}

/* ---------- 弹出面板 ---------- */
/** 勾选要同时显示的货币；已经选的排在最前面 */
@Composable
fun PickCash(b: Board, maxH: Dp, close: () -> Unit) {
    val c = b.s.conv; val m = c.measure("money") ?: return; var find by remember { mutableStateOf("") }; val now = c.cashNow(m); val first = remember { now }
    val list = remember(m, find) { val f = find.trim(); if (f.isEmpty()) m.units.sortedBy { u -> first.indexOf(u.id).let { if (it < 0) 99 else it } } else m.units.filter { it.sym.contains(f, true) || it.zh.contains(f, true) || it.en.contains(f, true) } }
    TextField(find, { find = it.take(20) }, Modifier.fillMaxWidth().padding(bottom = 10.dp), label = tr("搜索货币", "Search currencies"), singleLine = true)
    if (list.isEmpty()) Hint(tr("找不到这个货币", "No currency matches")) else Panel(Modifier.fillMaxWidth()) {
        LazyColumn(Modifier.heightIn(max = maxH)) {
            items(list.size, { list[it].id }) { i ->
                val u = list[i]; val on = u.id in now; val name = tr(u.zh, u.en)
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).toggleable(on, role = Role.Checkbox) { b.haptic(); c.toggleCash(m, u.id) }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(name, fontSize = 15.sp, fontWeight = FontWeight.Medium); if (u.sym != name) Text(u.sym, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 13.sp) }
                    Checkbox(if (on) ToggleableState.On else ToggleableState.Off, null)
                }
            }
        }
    }
    TextButton(tr("完成", "Done"), close, Modifier.fillMaxWidth().padding(top = 12.dp), colors = ButtonDefaults.textButtonColorsPrimary())
}

/** 选单位，同时列出现在的数换成每个单位是多少 */
@Composable
fun PickUnit(b: Board, side: Int, maxH: Dp, close: () -> Unit) {
    val c = b.s.conv; if (c.tool == "money") return PickCash(b, maxH * .8f, close); val m = c.measure() ?: return; val cur = c.units(m, side).id; val list = m.units
    Panel(Modifier.fillMaxWidth()) {
        LazyColumn(Modifier.heightIn(max = maxH), rememberLazyListState(maxOf(0, m.units.indexOfFirst { it.id == cur } - 3))) {
            items(list.size) { i ->
                val u = list[i]; val on = u.id == cur; val ink = if (on) vivid() else MiuixTheme.colorScheme.onSurface
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.RadioButton) { c.setUnit(m, side, u.id); close() }.semantics { selected = on }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(u.zh, u.en), Modifier.weight(1f), color = ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    val v = c.text(m, u)
                    Text(if (tr(u.zh, u.en) == u.sym) v else "$v ${u.sym}", Modifier.padding(start = 10.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp, maxLines = 1)
                    Box(Modifier.width(26.dp), contentAlignment = Alignment.CenterEnd) { if (on) Icon(Icons.Check, null, Modifier.size(18.dp), ink) }
                }
            }
        }
    }
}

@Composable
fun PickDate(b: Board, close: () -> Unit) {
    val c = b.s.conv; val zh = LocalZh.current; val start = if (c.picking == 0) c.from else c.to
    var y by remember { mutableIntStateOf(start.y) }; var m by remember { mutableIntStateOf(start.m) }; var d by remember { mutableIntStateOf(start.d) }
    val day = Day.safe(y, m, d); val style = MiuixTheme.textStyles.title3; val seen = if (shapeNow().low) 3 else 5
    Text("${day.text(zh)}  ${day.weekText(zh)}", Modifier.fillMaxWidth().padding(vertical = 8.dp), color = vivid(), fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    Panel(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 8.dp)) {
            val year = @Composable { w: Modifier -> NumberPicker(day.y, { y = it }, w, range = Day.MIN..Day.MAX, label = { if (zh) "$it 年" else "$it" }, textStyle = style, visibleItemCount = seen) }
            val month = @Composable { w: Modifier -> NumberPicker(day.m, { m = it }, w, range = 1..12, label = { if (zh) "$it 月" else monthEn[it - 1] }, wrapAround = true, textStyle = style, visibleItemCount = seen) }
            val date = @Composable { w: Modifier -> NumberPicker(day.d, { d = it }, w, range = 1..Day.len(day.y, day.m), label = { if (zh) "$it 日" else "$it" }, wrapAround = true, textStyle = style, visibleItemCount = seen) }
            if (zh) { year(Modifier.weight(1f)); month(Modifier.weight(1f)); date(Modifier.weight(1f)) } else { date(Modifier.weight(1f)); month(Modifier.weight(1f)); year(Modifier.weight(1f)) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(tr("今天", "Today"), { ConvState.today().let { y = it.y; m = it.m; d = it.d } }, Modifier.weight(1f))
        TextButton(tr("确定", "OK"), { if (c.picking == 0) c.from = day else c.to = day; close() }, Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
    }
}
