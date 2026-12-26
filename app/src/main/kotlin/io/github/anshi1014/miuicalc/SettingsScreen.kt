package io.github.anshi1014.miuicalc

import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.heightIn
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max
import kotlin.math.abs
import kotlin.math.roundToInt

private class Swatch(val zh: String, val en: String, val c: Int)
private val swatches = listOf(Swatch("小米橙", "Xiaomi orange", 0xFFFF6900.toInt()), Swatch("蓝", "Blue", 0xFF3482FF.toInt()), Swatch("青", "Teal", 0xFF00A6A6.toInt()), Swatch("绿", "Green", 0xFF1FAE54.toInt()), Swatch("黄", "Yellow", 0xFFF2A900.toInt()), Swatch("红", "Red", 0xFFF0413E.toInt()), Swatch("粉", "Pink", 0xFFF0568C.toInt()), Swatch("紫", "Purple", 0xFF8457F0.toInt()), Swatch("灰", "Grey", 0xFF6B7280.toInt()))
private class Built(val zh: String, val en: String, val look: Look)
private val built = listOf(Built("默认小米橙", "Default orange", Look()), Built("经典", "Classic", Look(layout = "casio", r = 34)), Built("圆润深色", "Round dark", Look(theme = "dark", r = 100, gap = 10)), Built("方正紧凑", "Square compact", Look(r = 18, gap = 4, wt = 500)))

@Composable
private fun Group(title: String, content: @Composable () -> Unit) { SmallTitle(title); Panel(Modifier.padding(horizontal = 12.dp).padding(bottom = 6.dp)) { content() } }

@Composable
private fun Pick(b: Board, title: String?, options: List<Pair<String, String>>, value: String, set: (String) -> Unit) {
    if (title != null) Text(title, Modifier.padding(start = 16.dp, top = 14.dp), fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
    Segment(b, options.map { it.second }, options.indexOfFirst { it.first == value }.coerceAtLeast(0), Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) { set(options[it].first) }
}

@Composable
fun Slide(title: String, range: IntRange, step: Int, value: Int, show: (Int) -> String, set: (Int) -> Unit) = if (LocalPage.current?.kit?.wet != null) WetSlide(title, range, step, value, show, set) else SliderPreference(
    value = value.toFloat(), onValueChange = { val n = ((it - range.first) / step).roundToInt() * step + range.first; if (n != value) set(n) },
    title = title, valueText = show(value), valueRange = range.first.toFloat()..range.last.toFloat(),
)

/** 选项慢慢展开和收起 */
@Composable
fun Fold(on: Boolean, content: @Composable () -> Unit) { val k = Motion.speed; AnimatedVisibility(on, enter = if (Motion.on) expandVertically(spring(1f, 380f * k * k)) + fadeIn(tween((320 / k).toInt(), (60 / k).toInt())) else EnterTransition.None, exit = if (Motion.on) shrinkVertically(spring(1f, 380f * k * k)) + fadeOut(tween((160 / k).toInt())) else ExitTransition.None) { Column(Modifier.fillMaxWidth()) { content() } } }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(b: Board, pal: Palette, tone: Int?, calm: Look, aim: Look, set: (Look, Boolean) -> Unit, onColor: () -> Unit, onSave: () -> Unit, onLang: (String) -> Unit, onAbout: () -> Unit) {
    val ver = version(androidx.compose.ui.platform.LocalContext.current)
    val s = b.s; val l = aim; val shown = s.look; val pct = { v: Int -> "$v%" }; val back = tr("返回", "Back")
    val glass = shown.isGlass; val mat = LocalPage.current != null; val list = rememberLazyListState(); val live = (glass || shown.frost) && android.os.Build.VERSION.SDK_INT >= 31
    val bar: @Composable () -> Unit = { SmallTopAppBar(tr("设置", "Settings"), color = if (live) Color.Transparent else clearIfGlass(MiuixTheme.colorScheme.surface), navigationIcon = { IconButton({ b.showPage(false) }) { Icon(Icons.Back(), back, Modifier.size(25.dp)) } }) }
    Pinned(live, mat, pal.dark, list, bar, { Preview(b, pal) }) {
                item {
                    Group(tr("样式", "Style")) {
                        Pick(b, null, listOf("flat" to tr("扁平", "Flat"), "glass" to tr("玻璃", "Glass")), l.skin) { set(l.copy(skin = it), false) }
                        Fold(!calm.isGlass) { Toggle(l.frost, { set(l.copy(frost = it), false) }, tr("高级材质", "Advanced textures"), summary = tr("卡片、弹窗和标题栏用高斯模糊", "Blur behind cards, sheets and the title bar")) }
                        if (canLiquid) Fold(calm.isGlass) { Toggle(l.liquid, { set(l.copy(liquid = it), false) }, tr("液态玻璃", "Liquid glass"), summary = tr("边缘会折射背景。需要安卓 13 以上，有些手机可能会卡顿", "Edges bend the background. Needs Android 13 or later and may lag on some phones")) }
                        Fold(calm.wet) { Pick(b, null, listOf("miuix" to "miuix", "ios" to "iOS"), l.kind) { set(l.copy(kind = it), false) } }
                        Fold(calm.wetKind == "miuix") { Toggle(l.same, { set(l.copy(same = it), false) }, tr("同步 iOS 玻璃的设置", "Use the iOS glass settings"), summary = tr("模糊、通透度和折射两边一起变", "Shares blur, clarity and refraction")) }
                        Fold(calm.isGlass || calm.frost) {
                            if (!glass) Slide(tr("模糊度", "Blur"), 0..40, 1, l.blurFlat, { "$it" }) { set(l.copy(blurFlat = it), false) } else if (shown.wet) Slide(tr("模糊度", "Blur"), 0..20, 1, l.wetBlur, { "$it" }) { set(l.wetBlur(it), false) } else Slide(tr("模糊度", "Blur"), 0..40, 1, l.blurGlass, { "$it" }) { set(l.copy(blurGlass = it), false) }
                        }
                        Fold(calm.isGlass) { if (shown.wet) Slide(tr("玻璃通透度", "Glass clarity"), 0..100, 5, l.wetClear, pct) { set(l.wetClear(it), false) } else Slide(tr("玻璃通透度", "Glass clarity"), 0..100, 5, l.clear, pct) { set(l.copy(clear = it), false) } }
                        Fold(calm.wet) { Slide(tr("折射强度", "Refraction"), 0..100, 5, l.wetBend, pct) { set(l.wetBend(it), false) } }
                        Fold(calm.wetKind == "miuix") { Slide(tr("反光", "Reflection"), 1..200, 1, l.shine, { "$it" }) { set(l.copy(shine = it), false) } }
                        val w = s.wallId(); val named = if (w.startsWith("p:")) tr("我的照片", "My photo") else Scenery.all.find { it.id == w }?.let { tr(it.zh, it.en) } ?: tr("无", "None")
                        ArrowPreference(tr("壁纸", "Wallpaper"), summary = named, onClick = { b.showWall(true) })
                    }
                }
                item {
                    Group(tr("键盘", "Keypad")) {
                        Pick(b, tr("布局", "Layout"), listOf("flow" to tr("上滑展开", "Swipe up"), "casio" to tr("经典样式", "Classic style")), l.layout) { set(l.copy(layout = it), true) }
                        ArrowPreference(tr("自定义按键位置", "Rearrange keys"), summary = tr("拖动换位，点按可以换成别的功能", "Drag to move, tap to change what a key does"), onClick = { b.showPage(false); b.edit(true) })
                        ArrowPreference(tr("自定义换算排布", "Rearrange converters"), summary = tr("长按拖动换位，点按可以隐藏", "Hold to drag, tap to hide ones you don't use"), onClick = { b.showPage(false); b.showConv(true); s.conv.edit(true) })
                    }
                }
                item {
                    Group(tr("颜色", "Colour")) {
                        Pick(b, null, listOf("system" to tr("跟随系统", "System"), "light" to tr("浅色", "Light"), "dark" to tr("深色", "Dark")), l.theme) { set(l.copy(theme = it), false) }
                        val phone = android.os.Build.VERSION.SDK_INT >= 31; val sys = l.sys && phone
                        if (tone != null) Toggle(l.auto && !sys, { set(l.copy(auto = it, sys = false), false) }, tr("主题色跟着壁纸", "Match wallpaper"), summary = tr("跟着 Miucalc 里的壁纸换", "Uses the wallpaper you set in Miucalc"))
                        if (phone) Toggle(sys, { set(l.copy(sys = it, auto = if (it) false else l.auto), false) }, tr("主题色跟着手机", "Match your phone"), summary = tr("用系统从桌面壁纸取的颜色", "Uses the colours your phone takes from its home screen"))
                        Text(tr("主题色", "Theme colour"), Modifier.padding(start = 16.dp), fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                        FlowRow(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val auto = l.auto && tone != null || sys
                            for (c in swatches) Dot(Brush.linearGradient(listOf(Color(c.c), Color(c.c))), Color(c.c), if (b.zh) c.zh else c.en, !auto && l.accent == c.c) { set(l.copy(accent = c.c, auto = false, sys = false), false) }
                            val own = !auto && swatches.none { it.c == l.accent }
                            Dot(if (own) Brush.linearGradient(listOf(Color(l.accent), Color(l.accent))) else Brush.sweepGradient(listOf(0xFFFF4433, 0xFFFFBB00, 0xFF33BB55, 0xFF00AADD, 0xFF6633FF, 0xFFEE44AA, 0xFFFF4433).map { Color(it) }), Color(l.accent), tr("自定义颜色", "Custom colour"), own, onColor)
                        }
                    }
                }
                item { Group(tr("图标", "App icon")) { IconPicker(b) } }
                item {
                    Group(tr("按键外观", "Key style")) {
                        Slide(tr("圆角", "Corner radius"), 0..100, 2, l.r, pct) { set(l.copy(r = it), false) }
                        Slide(tr("间距", "Spacing"), 2..14, 1, l.gap, { "$it" }) { set(l.copy(gap = it), true) }
                        Slide(tr("键盘高度", "Keypad height"), 80..115, 1, l.size, pct) { set(l.copy(size = it), true) }
                        Fold(!calm.isGlass) { Slide(tr("不透明度", "Opacity"), 0..100, 5, l.kop, pct) { set(l.copy(kop = it), false) } }
                    }
                }
                item {
                    Group(tr("字体", "Font")) {
                        Pick(b, null, listOf("sys" to tr("系统", "System"), "serif" to tr("衬线", "Serif"), "mono" to tr("等宽", "Mono")), l.font) { set(l.copy(font = it), false) }
                        Pick(b, tr("粗细", "Weight"), listOf("300" to tr("细", "Light"), "400" to tr("标准", "Regular"), "500" to tr("粗", "Bold")), "${l.wt}") { set(l.copy(wt = it.toInt()), false) }
                        Slide(tr("算式字号", "Expression size"), 70..140, 5, l.fs, pct) { set(l.copy(fs = it), false) }
                    }
                }
                item {
                    Group(tr("算式显示区", "Display")) {
                        val side = listOf("l" to tr("靠左", "Left"), "c" to tr("居中", "Centre"), "r" to tr("靠右", "Right"))
                        Pick(b, tr("算式", "Expression"), side, l.ex) { set(l.copy(ex = it), false) }
                        Pick(b, tr("结果", "Result"), side, l.rx) { set(l.copy(rx = it), false) }
                        Pick(b, tr("上下位置", "Position"), listOf("pad" to tr("贴近键盘", "Near keys"), "mid" to tr("居中", "Middle"), "split" to tr("上下分开", "Split")), l.vy) { set(l.copy(vy = it), false) }
                    }
                }
                item {
                    Group(tr("动画和手感", "Motion and touch")) {
                        Toggle(l.anim, { set(l.copy(anim = it), false) }, tr("动画", "Animations"), summary = tr("动画途中可以随时打断", "You can interrupt them at any point"))
                        Slide(tr("速度", "Speed"), 50..200, 5, l.speed, pct) { set(l.copy(speed = it), false) }
                        Slide(tr("弹性", "Bounce"), 0..60, 2, l.bounce, pct) { set(l.copy(bounce = it), false) }
                        Toggle(l.haptic, { set(l.copy(haptic = it), false) }, tr("按键振动", "Vibrate on key press"))
                    }
                }
                item {
                    val r = s.rules
                    Group(tr("计算", "Calculation")) {
                        Pick(b, tr("结果先显示", "Show results as"), listOf("auto" to tr("自动", "Auto"), "exact" to tr("分数", "Fraction"), "dec" to tr("小数", "Decimal")), r.first) { s.applyRules(r.copy(first = it)) }
                        Slide(tr("小数位数", "Decimal places"), -1..9, 1, r.fix, { if (it < 0) (if (b.zh) "自动" else "Auto") else "$it" }) { s.applyRules(r.copy(fix = it)) }
                        Toggle(r.sep, { s.applyRules(r.copy(sep = it)) }, tr("千位分隔符", "Thousands separator"), summary = tr("1234567 显示成 1,234,567", "Show 1234567 as 1,234,567"))
                        Toggle(r.pct, { s.applyRules(r.copy(pct = it)) }, tr("日常百分比", "Everyday percent"), summary = tr("打开后 200+10% = 220，关闭是 200.1", "On: 200+10% = 220. Off: 200.1"))
                    }
                }
                item { Group(tr("语言", "Language")) { Pick(b, null, listOf("system" to tr("跟随系统", "System"), "zh" to "中文", "en" to "English"), s.lang, onLang) } }
                item {
                    Group(tr("外观方案", "Saved looks")) {
                        for (p in built) ArrowPreference(if (b.zh) p.zh else p.en, onClick = { set(p.look.copy(flow = l.flow, casio = l.casio, haptic = l.haptic, anim = l.anim, skin = l.skin, frost = l.frost, auto = l.auto, sys = l.sys, clear = l.clear, blurFlat = l.blurFlat, blurGlass = l.blurGlass, blurLiquid = l.blurLiquid, liquid = l.liquid, bend = l.bend, kind = l.kind, mxBlur = l.mxBlur, mxClear = l.mxClear, mxBend = l.mxBend, shine = l.shine, same = l.same), true); s.toast("已套用“${p.zh}”", "Applied “${p.en}”") })
                        for (p in s.presets) Row(Modifier.fillMaxWidth().clickable { set(p.look, true); s.toast("已套用“${p.name}”", "Applied “${p.name}”") }.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, Modifier.weight(1f), fontWeight = androidx.compose.ui.text.font.FontWeight.Medium); TextButton(tr("删除", "Delete"), { s.presets.remove(p); s.save() }, minHeight = 40.dp, insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp))
                        }
                        ArrowPreference(tr("保存现在的外观", "Save the current look"), summary = tr("包括按键位置", "Includes key positions"), onClick = onSave)
                    }
                }
                item { Group(tr("关于", "About")) { ArrowPreference(tr("关于 Miucalc", "About Miucalc"), summary = tr("版本 ", "Version ") + ver, onClick = onAbout) } }
    }
}

/** 标题和预览固定在上面。新系统里列表会从底下滚过去，那一条实时模糊；旧系统的列表停在预览下面 */
@Composable
private fun Pinned(live: Boolean, mat: Boolean, dark: Boolean, state: LazyListState, bar: @Composable () -> Unit, preview: @Composable () -> Unit, items: LazyListScope.() -> Unit) {
    val roll = remember(state) { { state.isScrollInProgress } }; val base = MiuixTheme.colorScheme.surface; val end = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val sh = shapeNow(); val rim = ((sh.w - 720) / 2).coerceAtLeast(0f).dp
    // 横放：标题和预览在左边，选项在右边
    if (sh.side) return Box(Modifier.fillMaxSize().pointerInput(Unit) {}.background(clearIfGlass(base)).sides(), contentAlignment = Alignment.TopCenter) {
        Row(Modifier.widthIn(max = 1080.dp).fillMaxSize()) {
            Column(Modifier.weight(.43f)) { bar(); preview() }
            LazyColumn(Modifier.weight(.57f).fillMaxSize().mover(roll, true), state, PaddingValues(top = (if (sh.low) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()) + 8.dp, bottom = end), content = items)
        }
    }
    if (android.os.Build.VERSION.SDK_INT < 31) return Column(Modifier.fillMaxSize().pointerInput(Unit) {}.background(clearIfGlass(base)), horizontalAlignment = Alignment.CenterHorizontally) {
        bar(); Box(Modifier.padding(horizontal = rim)) { preview() }; LazyColumn(Modifier.weight(1f).fillMaxWidth().mover(roll, true).then(if (mat) Modifier.fadeTop() else Modifier), state, PaddingValues(start = rim, end = rim, bottom = end), content = items)
    }
    val layer = rememberGraphicsLayer(); var top by remember { mutableIntStateOf(0) }; val d = LocalDensity.current
    val on = { if (state.firstVisibleItemIndex > 0) 1f else (state.firstVisibleItemScrollOffset / with(d) { 28.dp.toPx() }).coerceIn(0f, 1f) }
    Box(Modifier.fillMaxSize().pointerInput(Unit) {}.background(clearIfGlass(base))) {
        LazyColumn(Modifier.fillMaxSize().mover(roll, true).drawWithContent { val whole = this; shot(layer) { whole.drawContent() }; drawLayer(layer) }, state, PaddingValues(start = rim, end = rim, top = with(d) { top.toDp() }, bottom = end), content = items)
        Box(Modifier.fillMaxWidth().lid().onSizeChanged { top = it.height }.pointerInput(Unit) {}) {
            Spacer(Modifier.matchParentSize().then(if (live) Modifier.haze(layer, base, dark) { state.firstVisibleItemScrollOffset; on() } else Modifier.background(clearIfGlass(base))))
            Column { bar(); Box(Modifier.padding(horizontal = rim)) { preview() } }
        }
    }
}

/** 一个颜色。选中时外圈从里面长出来 */
@Composable
private fun Dot(fill: Brush, ring: Color, name: String, on: Boolean, click: () -> Unit) {
    val k = remember { Animatable(if (on) 1f else 0f) }; val busy = remember { { abs(k.value - k.targetValue) > .03f || k.isRunning && abs(k.velocity) > .6f } }
    LaunchedEffect(on) { val z = Motion.speed * Motion.speed; if (Motion.on) k.animateTo(if (on) 1f else 0f, if (on) spring(.7f, 900f * z) else spring(1f, 1100f * z)) else k.snapTo(if (on) 1f else 0f) }
    val draw: DrawScope.() -> Unit = {
        val v = k.value; val r = size.minDimension / 2; val w = 2.5.dp.toPx(); drawCircle(fill, r - 5.dp.toPx()); if (v > .01f) drawCircle(ring.copy(alpha = ring.alpha * v.coerceIn(0f, 1f)), (r - 5.dp.toPx() + (5.dp.toPx() - w / 2) * v).coerceAtMost(r - w / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(w))
    }
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = click).semantics { contentDescription = name; selected = on }.mover(busy, dot = true).drawBehind(draw))
}

fun version(ctx: Context): String = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
private const val REPO = "https://github.com/anshi-1014/miucalc"

fun browse(ctx: Context, s: CalcState, u: String) { try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) } catch (_: ActivityNotFoundException) { s.toast("手机里没有可以打开链接的 App", "No app on this phone can open links") } }

/** 列表顶端淡出，玻璃样式时才不会被硬生生切断 */
private fun Modifier.fadeTop() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent(); val h = 14.dp.toPx(); drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, h), size = Size(size.width, h), blendMode = BlendMode.DstIn)
}

/** 显示区顶端的小提示，不挡按键 */
@Composable
fun UpdateHint(r: Release, low: Float, open: () -> Unit, skip: () -> Unit) {
    val no = tr("跳过这个版本", "Skip this version")
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = (58 + low).dp), contentAlignment = Alignment.TopCenter) {
        Row(Modifier.pane(Pane.PILL, pct = 100).clip(CircleShape).background(clearIfGlass(MiuixTheme.colorScheme.surfaceContainerHigh)).height(38.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("有新版本 ", "Update available: ") + r.version, Modifier.clickable(role = Role.Button, onClick = open).padding(start = 16.dp, end = 6.dp, top = 9.dp, bottom = 9.dp), color = vivid(), fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            Box(Modifier.size(38.dp).clickable(role = Role.Button, onClick = skip).semantics { contentDescription = no }, contentAlignment = Alignment.Center) { Text("×", color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 18.sp) }
        }
    }
}

@Composable
fun UpdateNotes(s: CalcState, maxH: androidx.compose.ui.unit.Dp, close: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current; val r = remember { s.found } ?: return
    Text("${version(ctx)}  →  ${r.version}", Modifier.fillMaxWidth().padding(bottom = 12.dp), color = vivid(), fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    if (r.notes.isNotEmpty()) Panel(Modifier.fillMaxWidth()) { Text(r.notes, Modifier.heightIn(max = maxH).verticalScroll(rememberScrollState()).padding(16.dp), fontSize = 14.sp) }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(tr("跳过这个版本", "Skip this version"), { s.skip = r.version; s.found = null; s.save(); close() }, Modifier.weight(1f))
        TextButton(tr("去下载", "Download"), { browse(ctx, s, r.url); close() }, Modifier.weight(1f), colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary())
    }
}

/** 关于：除了检查更新，链接都交给浏览器 */
@Composable
fun About(s: CalcState, onUpdate: () -> Unit, onLicense: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current; val scope = rememberCoroutineScope(); var state by remember { mutableStateOf("") }
    fun check() {
        if (state == "busy") return; state = "busy"
        scope.launch { state = try { val mine = version(ctx); val r = Updates.latest(mine); s.checked = System.currentTimeMillis(); val up = Updates.newer(r.version, mine); s.skip = ""; s.found = r.takeIf { up }; s.save(); if (up) { onUpdate(); "" } else "ok" } catch (_: java.io.IOException) { "fail" } }
    }
    fun go(u: String) = browse(ctx, s, u)
    val icon = remember { val d = ctx.packageManager.getApplicationIcon(ctx.packageName); val n = 216; Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888).also { d.setBounds(0, 0, n, n); d.draw(Canvas(it)) }.asImageBitmap() }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(icon, null, Modifier.size(72.dp)); Text("Miucalc", Modifier.padding(top = 10.dp), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
        Text(tr("版本 ", "Version ") + version(ctx), Modifier.padding(top = 2.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp)
    }
    Panel(Modifier.fillMaxWidth()) {
        ArrowPreference(tr("检查更新", "Check for updates"), summary = when (state) { "busy" -> tr("正在检查…", "Checking…"); "ok" -> tr("已经是最新版本", "You have the latest version"); "fail" -> tr("查不到。检查网络后再试一次", "Couldn't check. Check your connection and try again"); else -> tr("点一下马上检查", "Tap to check now") }, onClick = { check() })
        Toggle(s.auto, { s.auto = it; s.save() }, tr("自动检查更新", "Check automatically"), summary = tr("每天最多一次，有新版本才提示", "At most once a day. You'll only see a message when there's an update"))
        ArrowPreference(tr("源码", "Source code"), summary = REPO.removePrefix("https://"), onClick = { go(REPO) })
        ArrowPreference(tr("反馈问题", "Report a problem"), summary = "GitHub Issues", onClick = { go("$REPO/issues") })
        ArrowPreference(tr("开源授权", "Open-source licences"), onClick = onLicense)
    }
}

/** 顶部预览：改什么马上看得到 */
@Composable
private fun Preview(b: Board, pal: Palette) {
    val l = b.s.look; val path = remember { Path() }; val ids = listOf("frac", "sqrt", "7", "8", "add", "eq"); val sample = remember { rowOf(listOf(Node(T.SQRT, "", listOf(chars("8"))), ch("×"), ch("3"), Node(T.POW, "", listOf(chars("2"))))) }; val answer = remember { rowOf(listOf(Node(T.VAR, "=")) + chars("18") + Node(T.SQRT, "", listOf(chars("2")))) }
    val glass = LocalPage.current != null; val wet = LocalPage.current?.kit?.soaked == true
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 6.dp).spot(16.dp).pane(if (l.isGlass) Pane.RIM else Pane.KEY, 16.dp), colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(color = if (glass && !l.isGlass) (if (pal.dark) Color(0x3D000000) else Color(0x14000000)) else clearIfGlass(if (pal.dark) Color(0xFF111111) else Color(0xFFEFEFF1)))) {
        Column(Modifier.padding(14.dp)) {
            Spacer(Modifier.fillMaxWidth().height(92.dp).drawBehind {
                val g = drawContext.canvas.nativeCanvas; val w = size.width / density; val h = size.height / density; g.save(); g.scale(density, density)
                if (pal.casio) b.pen.rect(g, 0f, 0f, w, h, 12f, 0xFFC8D2BE.toInt()); val x = lay(sample, 19f * l.fs / 100, b.pen); val r = lay(answer, 25f * l.fs / 100, b.pen)
                fun at(a: String, bw: Float) = when (a) { "l" -> 10f; "c" -> (w - bw) / 2; else -> w - 10 - bw }
                val eh = x.a + x.d; val rh = r.a + r.d; val room = max(0f, h - 10 - eh - rh - 6); val sh = if (l.vy == "mid") room / 2 else 0f; val ry = h - 5 - sh
                b.pen.draw(g, r, at(l.rx, r.w), ry - r.d, pal.show, pal.showOp); b.pen.draw(g, x, at(l.ex, x.w), if (l.vy == "split") 5 + x.a else ry - rh - 6 - x.d, pal.show, pal.showOp, .55f); g.restore()
            })
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(l.gap.dp)) { for (id in ids) { val live = remember(id) { Live(androidx.compose.runtime.mutableFloatStateOf(0f)) }; live.tint = pal.wash(id); live.ta = pal.dye(id); Spacer(Modifier.weight(1f).height(40.dp).pane(Pane.KEY, pct = l.r, live = live).drawBehind { keyCap(b.pen, l, pal, id, true, 18f, path, glassy = glass && l.isGlass, round = glass, wet = wet) }) } }
        }
    }
}
