package io.github.anshi1014.miuicalc

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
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
    Row(Modifier.width(width).height(36.dp).pane(Pane.PILL, pct = 100).pointerInput(b) {
        segmentTouch(2, 3.dp.toPx(), { b.conv.v }, { b.haptic() }, { b.dragConv(it) }, { i, v -> if ((i == 1) != b.convOn) b.haptic(); b.showConv(i == 1, v) }) { b.haptic(); b.showConv(it == 1) }
    }.drawBehind {
        b.frame; val p = 3.dp.toPx(); val w = (size.width - 2 * p) / 2; val x = p + b.conv.v.coerceIn(-.04f, 1.04f) * w; val r = size.height / 2
        drawRoundRect(track, cornerRadius = CornerRadius(r)); drawRoundRect(thumb, Offset(x, p), Size(w, size.height - 2 * p), CornerRadius(r - p))
    }) {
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

/** 换算首页。每个图标自己算位置，换位和隐藏时用弹簧滑过去 */
@Composable
fun ConvertHome(b: Board) {
    val c = b.s.conv; val edit = c.editing
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 56.dp)) {
        val h = ((maxHeight - 24.dp) / 5).coerceIn(92.dp, 118.dp); val w = (maxWidth - 24.dp) / 3; val rows = (c.order.size + 2) / 3; val low = (c.hidden.size + 2) / 3; val head = 52.dp
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
            Box(Modifier.fillMaxWidth().height(h * rows + if (edit) head + h * maxOf(1, low) else 0.dp)) {
                if (edit) Column(Modifier.offset(y = h * rows).fillMaxWidth().padding(horizontal = 12.dp)) {
                    HorizontalDivider(); Text(if (c.hidden.isEmpty()) tr("点上面的图标，就会收到这里", "Tap an icon above to hide it here") else tr("已隐藏，点一下放回去", "Hidden. Tap to put back"), Modifier.padding(top = 14.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp)
                }
                for (t in Tool.all) key(t.id) {
                    val i = c.order.indexOf(t.id); val gone = i < 0
                    if (!gone || edit) { val k = if (gone) c.hidden.indexOf(t.id).coerceAtLeast(0) else i; Tile(b, t, gone, w, h, w * (k % 3), h * (k / 3) + if (gone) h * rows + head else 0.dp) }
                }
            }
        }
    }
}

@Composable
private fun Tile(b: Board, t: Tool, gone: Boolean, w: Dp, h: Dp, x: Dp, y: Dp) {
    val glass = LocalPage.current != null
    val c = b.s.conv; val l = b.s.look; val edit = c.editing; val d = LocalDensity.current; val scope = rememberCoroutineScope()
    val tx = with(d) { x.toPx() }; val ty = with(d) { y.toPx() }; val wp = with(d) { w.toPx() }; val hp = with(d) { h.toPx() }
    val ax = remember { Animatable(tx) }; val ay = remember { Animatable(ty) }; var held by remember { mutableStateOf(false) }
    val sp: AnimationSpec<Float> = if (l.anim) spring<Float>(1 - l.bounce / 100f, 360f * l.speed / 100f * l.speed / 100f) else snap()
    LaunchedEffect(tx, ty, held) { if (!held) { launch { ax.animateTo(tx, sp) }; ay.animateTo(ty, sp) } }
    val src = remember { MutableInteractionSource() }; val down by src.collectIsPressedAsState(); val k = pressScale(down && !held, .92f, l); val grow = pressScale(held, 1.12f, l)
    val name = tr(t.zh, t.en); val act = if (!edit) null else if (gone) tr("放回去", "put back") else tr("隐藏", "hide"); val fwd = tr("往前移", "Move earlier"); val bwd = tr("往后移", "Move later")
    Box(
        Modifier.zIndex(if (held) 1f else 0f).offset { IntOffset(ax.value.roundToInt(), ay.value.roundToInt()) }.size(w, h).padding(4.dp)
            .graphicsLayer { val z = k * grow; scaleX = z; scaleY = z; alpha = if (gone) .55f else 1f }.pane(Pane.KEY, 22.dp).clip(RoundedCornerShape(22.dp))
            .then(if (held && !glass) Modifier.background(MiuixTheme.colorScheme.surfaceContainerHigh) else Modifier)
            .clickable(src, LocalIndication.current, onClickLabel = act, role = Role.Button) { b.haptic(); if (edit) c.toggle(t.id) else { c.open(t.id); b.showTool(true) } }
            .semantics { if (edit && !gone) customActions = listOf(CustomAccessibilityAction(fwd) { c.move(t.id, c.order.indexOf(t.id) - 1); true }, CustomAccessibilityAction(bwd) { c.move(t.id, c.order.indexOf(t.id) + 1); true }) }
            .then(if (edit && !gone) Modifier.pointerInput(t.id, wp, hp) {
                var pos = Offset.Zero
                detectDragGesturesAfterLongPress(onDragStart = { pos = Offset(ax.value, ay.value); held = true; b.haptic() }, onDragEnd = { held = false; b.s.save() }, onDragCancel = { held = false; b.s.save() }) { e, m ->
                    e.consume(); pos += m; scope.launch { ax.snapTo(pos.x) }; scope.launch { ay.snapTo(pos.y) }
                    val col = ((pos.x + wp / 2) / wp).toInt().coerceIn(0, 2); val row = ((pos.y + hp / 2) / hp).toInt().coerceAtLeast(0); val j = min(row * 3 + col, c.order.size - 1)
                    if (j != c.order.indexOf(t.id)) { c.move(t.id, j); b.haptic() }
                }
            } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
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

/** 一个换算工具：标题、内容、键盘 */
@Composable
fun ToolScreen(b: Board, pal: Palette, onUnit: (Int) -> Unit, onDate: (Int) -> Unit) {
    val c = b.s.conv; val t = Tool.of(c.tool); val back = tr("返回", "Back")
    Column(Modifier.fillMaxSize().pointerInput(Unit) {}.statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp)) {
            IconButton({ b.showTool(false) }, Modifier.align(Alignment.CenterStart), minHeight = 46.dp, minWidth = 46.dp) { Icon(Icons.Back(), back, Modifier.size(25.dp)) }
            Text(tr(t.zh, t.en), Modifier.align(Alignment.Center), fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val full = maxHeight; val keys = c.tool != "date" || c.modeOf() == 1; val pad = (full * (if (b.short) .42f else .46f) * b.s.look.size / 100f).coerceIn(full * .36f, 340.dp) + if (c.tool == "radix") 46.dp else 0.dp
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(if (b.short) 8.dp else 10.dp)) {
                    when (c.tool) { "radix" -> RadixBody(b); "date" -> DateBody(b, onDate); in Tools.all -> FormBody(b); "money" -> MoneyBody(b, onUnit); else -> Units.of(c.tool)?.let { UnitBody(b, it, onUnit) } }
                }
                if (keys) { Spacer(Modifier.height(8.dp)); Pad(b, pal, pad) }
            }
        }
    }
}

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
        Text(t, color = if (on) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface, autoSize = TextAutoSize.StepBased(10.sp, big.sp, 1.sp), fontFamily = l.family(), fontWeight = FontWeight(l.wt), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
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
    else if (m.id == "money") Hint("1 ${a.sym} = ${Fmt.sig(Units.convert(Q.of(1), a, z), 6, b.s.rules.sep)} ${z.sym}")
    else if (!m.neg) Hint("1 ${tr(a.zh, a.sym)} = ${Fmt.num(Units.convert(Q.of(1), a, z), b.s.rules.sep)} ${tr(z.zh, z.sym)}")
}

/** 汇率：进来就更新；没网就用上次的，并说明是哪一天的 */
@Composable
private fun MoneyBody(b: Board, onUnit: (Int) -> Unit) {
    val c = b.s.conv; val r = c.rates; val ver = version(LocalContext.current); val scope = rememberCoroutineScope(); LaunchedEffect(Unit) { c.refresh(ver) }
    val again = { scope.launch { c.refresh(ver, true) }; Unit }
    if (r == null) return Panel(Modifier.fillMaxWidth(), PaddingValues(20.dp)) {
        Text(if (c.busy || !c.offline) tr("正在拿最新汇率…", "Getting the latest rates…") else tr("还没有汇率。连上网络后再试一次。", "No rates yet. Connect to the internet and try again."), Modifier.fillMaxWidth(), fontSize = 15.sp, textAlign = TextAlign.Center)
        if (c.offline && !c.busy) TextButton(tr("再试一次", "Try again"), again, Modifier.fillMaxWidth().padding(top = 14.dp), colors = ButtonDefaults.textButtonColorsPrimary())
    }
    UnitBody(b, r.m, onUnit)
    val day = r.day(c.units(r.m, 0).id, c.units(r.m, 1).id)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = tr("更新汇率", "Update rates"), role = Role.Button, onClick = again).padding(vertical = 4.dp)) {
        Hint(if (c.busy) tr("正在更新…", "Updating…") else if (c.offline) tr("没连上网，用的是 $day 的汇率。点这里再试", "Offline. Using rates from $day. Tap to try again") else tr("$day 的汇率，点这里更新", "Rates from $day. Tap to update"))
    }
    Hint(tr("这是参考汇率，银行和换钱店的价钱会不一样。", "These are reference rates. Banks and money changers will differ."))
}

@Composable
private fun RadixBody(b: Board) {
    val c = b.s.conv; val names = listOf(tr("二进制", "Binary") to "BIN", tr("八进制", "Octal") to "OCT", tr("十进制", "Decimal") to "DEC", tr("十六进制", "Hexadecimal") to "HEX")
    Panel(Modifier.fillMaxWidth()) {
        for ((i, r) in Radix.all.withIndex()) {
            val on = i == c.act(); val t = Radix.show(Radix.text(c.radix, r), r, b.s.rules.sep)
            Row(Modifier.fillMaxWidth().heightIn(min = if (b.short) 54.dp else 62.dp).clickable(role = Role.RadioButton) { c.pick(i) }.semantics { selected = on }.padding(horizontal = 16.dp, vertical = if (b.short) 4.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(92.dp)) { Text(names[i].first, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1); Text(names[i].second, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 12.sp) }
                Text(t, Modifier.weight(1f), color = if (on) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface, fontSize = (if (t.length <= 14) 25 else if (t.length <= 26) 18 else 14).sp, fontFamily = b.s.look.family(), fontWeight = FontWeight(b.s.look.wt), textAlign = TextAlign.End)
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
                Text(value, Modifier.weight(1f, false), color = if (on) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface, autoSize = TextAutoSize.StepBased(11.sp, 22.sp, 1.sp), fontFamily = b.s.look.family(), fontWeight = FontWeight(b.s.look.wt), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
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
    val c = b.s.conv; val all = Tools.all[c.tool]!!; val f = c.form(); val sep = b.s.rules.sep
    if (all.size > 1) Modes(b, all.map { tr(it.zh, it.en) })
    Panel(Modifier.fillMaxWidth()) {
        f.fields.forEachIndexed { i, x -> InRow(b, tr(x.zh, x.en), Fmt.typed(c.raw(x), sep), tr(x.unit, x.unitEn), i == c.act()) { c.pick(i) }; if (i < f.fields.size - 1) HorizontalDivider(Modifier.padding(horizontal = 16.dp)) }
    }
    OutCard(b, c.outs())
    if (f.noteZh.isNotEmpty()) Hint(tr(f.noteZh, f.noteEn))
}

@Composable
private fun DateBody(b: Board, onDate: (Int) -> Unit) {
    val c = b.s.conv; val zh = LocalZh.current; val gap = c.modeOf() == 0
    fun plural(n: Int, w: String) = "$n $w" + if (n == 1) "" else "s"
    Modes(b, listOf(tr("相差几天", "Days between"), tr("加减天数", "Add or subtract")))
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

/* ---------- 键盘：和计算器用同一套键帽，外观设置会一起生效 ---------- */
@Composable
private fun Pad(b: Board, pal: Palette, height: Dp) {
    val c = b.s.conv; val hex = c.tool == "radix"; val r = if (hex) c.radixOf() else 10; val n = b.s.look.gap.dp; val single = c.tool == "date"
    val left = if (single || Units.of(c.tool)?.neg == true) "neg" else "00"; val unit = c.tool == "money" || Units.of(c.tool) != null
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
    var down by remember { mutableStateOf(false) }; val scale = pressScale(down, .9f, look); val live by rememberUpdatedState(on)
    val tap = { b.s.conv.press(if (id == "swap") "next" else id) }; val act by rememberUpdatedState(tap)
    Spacer(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (on) 1f else .35f }
            .semantics { contentDescription = name; role = Role.Button; if (on) onClick { tap(); true } else disabled() }
            .pointerInput(id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false); if (!live) return@awaitEachGesture
                    down = true; b.haptic(); var held = false; val job: Job? = if (id == "del") scope.launch { delay(420); while (true) { held = true; act(); delay(70) } } else null
                    try { val up = waitForUpOrCancellation(); if (up != null) { up.consume(); if (!held) act() } } finally { down = false; job?.cancel() }
                }
            }
            .pane(Pane.KEY, pct = look.r)
            .drawBehind { val w = size.width / density; val h = min(size.height / density, w); val f = if (k.kind == Kind.FN) min(h * .43f, w * .3f).coerceIn(9f, 20f) else min(h * .46f, w * .4f).coerceIn(14f, 34f); keyCap(b.pen, look, pal, id, true, f, path, glow = if (down) 1f else 0f, glassy = glass) },
    )
}

/* ---------- 弹出面板 ---------- */
/** 选单位，同时列出现在的数换成每个单位是多少 */
@Composable
fun PickUnit(b: Board, side: Int, maxH: Dp, close: () -> Unit) {
    val c = b.s.conv; val m = c.measure() ?: return; val cur = c.units(m, side).id; val money = m.id == "money"; var find by remember { mutableStateOf("") }
    val list = remember(m, find) { val f = find.trim(); if (f.isEmpty()) m.units else m.units.filter { it.sym.contains(f, true) || it.zh.contains(f, true) || it.en.contains(f, true) } }
    if (money) TextField(find, { find = it.take(20) }, Modifier.fillMaxWidth().padding(bottom = 10.dp), label = tr("搜索货币", "Search currencies"), singleLine = true)
    if (list.isEmpty()) return Hint(tr("找不到这个货币", "No currency matches"))
    Panel(Modifier.fillMaxWidth()) {
        LazyColumn(Modifier.heightIn(max = maxH), rememberLazyListState(maxOf(0, m.units.indexOfFirst { it.id == cur } - 3))) {
            items(list.size) { i ->
                val u = list[i]; val on = u.id == cur; val ink = if (on) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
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
    val day = Day.safe(y, m, d); val style = MiuixTheme.textStyles.title3
    Text("${day.text(zh)}  ${day.weekText(zh)}", Modifier.fillMaxWidth().padding(vertical = 8.dp), color = MiuixTheme.colorScheme.primary, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    Panel(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 8.dp)) {
            val year = @Composable { w: Modifier -> NumberPicker(day.y, { y = it }, w, range = Day.MIN..Day.MAX, label = { if (zh) "$it 年" else "$it" }, textStyle = style) }
            val month = @Composable { w: Modifier -> NumberPicker(day.m, { m = it }, w, range = 1..12, label = { if (zh) "$it 月" else monthEn[it - 1] }, wrapAround = true, textStyle = style) }
            val date = @Composable { w: Modifier -> NumberPicker(day.d, { d = it }, w, range = 1..Day.len(day.y, day.m), label = { if (zh) "$it 日" else "$it" }, wrapAround = true, textStyle = style) }
            if (zh) { year(Modifier.weight(1f)); month(Modifier.weight(1f)); date(Modifier.weight(1f)) } else { date(Modifier.weight(1f)); month(Modifier.weight(1f)); year(Modifier.weight(1f)) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(tr("今天", "Today"), { ConvState.today().let { y = it.y; m = it.m; d = it.d } }, Modifier.weight(1f))
        TextButton(tr("确定", "OK"), { if (c.picking == 0) c.from = day else c.to = day; close() }, Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
    }
}
