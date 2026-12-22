package io.github.anshi1014.miuicalc

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

private class Swatch(val zh: String, val en: String, val c: Int)
private val swatches = listOf(Swatch("小米橙", "Xiaomi orange", 0xFFFF6900.toInt()), Swatch("蓝", "Blue", 0xFF3482FF.toInt()), Swatch("青", "Teal", 0xFF00A6A6.toInt()), Swatch("绿", "Green", 0xFF1FAE54.toInt()), Swatch("黄", "Yellow", 0xFFF2A900.toInt()), Swatch("红", "Red", 0xFFF0413E.toInt()), Swatch("粉", "Pink", 0xFFF0568C.toInt()), Swatch("紫", "Purple", 0xFF8457F0.toInt()), Swatch("灰", "Grey", 0xFF6B7280.toInt()))
private class Built(val zh: String, val en: String, val look: Look)
private val built = listOf(Built("默认小米橙", "Default orange", Look()), Built("经典", "Classic", Look(layout = "casio", r = 34)), Built("圆润深色", "Round dark", Look(theme = "dark", r = 100, gap = 10)), Built("方正紧凑", "Square compact", Look(r = 18, gap = 4, wt = 500)))

@Composable
private fun Group(title: String, content: @Composable () -> Unit) { SmallTitle(title); Card(Modifier.padding(horizontal = 12.dp).padding(bottom = 6.dp)) { content() } }

@Composable
private fun Pick(title: String?, options: List<Pair<String, String>>, value: String, set: (String) -> Unit) {
    if (title != null) Text(title, Modifier.padding(start = 16.dp, top = 14.dp), fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
    TabRowWithContour(options.map { it.second }, options.indexOfFirst { it.first == value }.coerceAtLeast(0), { set(options[it].first) }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), maxWidth = 200.dp)
}

@Composable
private fun Slide(title: String, range: IntRange, step: Int, value: Int, show: (Int) -> String, set: (Int) -> Unit) = SliderPreference(
    value = value.toFloat(), onValueChange = { val n = ((it - range.first) / step).roundToInt() * step + range.first; if (n != value) set(n) },
    title = title, valueText = show(value), valueRange = range.first.toFloat()..range.last.toFloat(),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(b: Board, pal: Palette, hasBg: Boolean, set: (Look, Boolean) -> Unit, onColor: () -> Unit, onSave: () -> Unit, onPickBg: () -> Unit, onLang: (String) -> Unit, onLicense: () -> Unit) {
    val s = b.s; val l = s.look; val pct = { v: Int -> "$v%" }; val back = tr("返回", "Back")
    Scaffold(topBar = { SmallTopAppBar(tr("设置", "Settings"), navigationIcon = { IconButton({ b.showPage(false) }) { Icon(MiuixIcons.Back, back) } }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
            Preview(b, pal)
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())) {
                item {
                    Group(tr("键盘", "Keypad")) {
                        Pick(tr("布局", "Layout"), listOf("flow" to tr("上滑展开", "Swipe up"), "casio" to tr("经典样式", "Classic style")), l.layout) { set(l.copy(layout = it), true) }
                        ArrowPreference(tr("自定义按键位置", "Rearrange keys"), summary = tr("拖动换位，点按可以换成别的功能", "Drag to move, tap to change what a key does"), onClick = { b.showPage(false); b.edit(true) })
                    }
                }
                item {
                    Group(tr("颜色", "Colour")) {
                        Pick(null, listOf("system" to tr("跟随系统", "System"), "light" to tr("浅色", "Light"), "dark" to tr("深色", "Dark")), l.theme) { set(l.copy(theme = it), false) }
                        Text(tr("主题色", "Theme colour"), Modifier.padding(start = 16.dp), fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                        FlowRow(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (c in swatches) Dot(Brush.linearGradient(listOf(Color(c.c), Color(c.c))), Color(c.c), if (b.zh) c.zh else c.en, l.accent == c.c) { set(l.copy(accent = c.c), false) }
                            val own = swatches.none { it.c == l.accent }
                            Dot(if (own) Brush.linearGradient(listOf(Color(l.accent), Color(l.accent))) else Brush.sweepGradient(listOf(0xFFFF4433, 0xFFFFBB00, 0xFF33BB55, 0xFF00AADD, 0xFF6633FF, 0xFFEE44AA, 0xFFFF4433).map { Color(it) }), Color(l.accent), tr("自定义颜色", "Custom colour"), own, onColor)
                        }
                    }
                }
                item {
                    Group(tr("按键外观", "Key style")) {
                        Slide(tr("圆角", "Corner radius"), 0..100, 2, l.r, pct) { set(l.copy(r = it), false) }
                        Slide(tr("间距", "Spacing"), 2..14, 1, l.gap, { "$it" }) { set(l.copy(gap = it), true) }
                        Slide(tr("键盘高度", "Keypad height"), 80..115, 1, l.size, pct) { set(l.copy(size = it), true) }
                        Slide(tr("不透明度", "Opacity"), 0..100, 5, l.kop, pct) { set(l.copy(kop = it), false) }
                    }
                }
                item {
                    Group(tr("字体", "Font")) {
                        Pick(null, listOf("sys" to tr("系统", "System"), "serif" to tr("衬线", "Serif"), "mono" to tr("等宽", "Mono")), l.font) { set(l.copy(font = it), false) }
                        Pick(tr("粗细", "Weight"), listOf("300" to tr("细", "Light"), "400" to tr("标准", "Regular"), "500" to tr("粗", "Bold")), "${l.wt}") { set(l.copy(wt = it.toInt()), false) }
                        Slide(tr("算式字号", "Expression size"), 70..140, 5, l.fs, pct) { set(l.copy(fs = it), false) }
                    }
                }
                item {
                    Group(tr("背景图片", "Background image")) {
                        ArrowPreference(if (hasBg) tr("更换图片", "Change image") else tr("选择图片", "Choose image"), onClick = onPickBg)
                        if (hasBg) {
                            SwitchPreference(l.bg, { set(l.copy(bg = it), false) }, tr("显示背景图", "Show background image"))
                            Slide(tr("模糊", "Blur"), 0..40, 1, l.blur, { "$it" }) { set(l.copy(blur = it), false) }
                            Slide(tr("遮罩", "Dimming"), 0..90, 5, l.dim, pct) { set(l.copy(dim = it), false) }
                        }
                    }
                }
                item {
                    Group(tr("动画和手感", "Motion and touch")) {
                        SwitchPreference(l.anim, { set(l.copy(anim = it), false) }, tr("动画", "Animations"), summary = tr("动画途中可以随时打断", "You can interrupt them at any point"))
                        Slide(tr("速度", "Speed"), 50..200, 5, l.speed, pct) { set(l.copy(speed = it), false) }
                        Slide(tr("弹性", "Bounce"), 0..60, 2, l.bounce, pct) { set(l.copy(bounce = it), false) }
                        SwitchPreference(l.haptic, { set(l.copy(haptic = it), false) }, tr("按键振动", "Vibrate on key press"))
                    }
                }
                item {
                    val r = s.rules
                    Group(tr("计算", "Calculation")) {
                        Pick(tr("结果先显示", "Show results as"), listOf("auto" to tr("自动", "Auto"), "exact" to tr("分数", "Fraction"), "dec" to tr("小数", "Decimal")), r.first) { s.applyRules(r.copy(first = it)) }
                        Slide(tr("小数位数", "Decimal places"), -1..9, 1, r.fix, { if (it < 0) (if (b.zh) "自动" else "Auto") else "$it" }) { s.applyRules(r.copy(fix = it)) }
                        SwitchPreference(r.sep, { s.applyRules(r.copy(sep = it)) }, tr("千位分隔符", "Thousands separator"), summary = tr("1234567 显示成 1,234,567", "Show 1234567 as 1,234,567"))
                        SwitchPreference(r.pct, { s.applyRules(r.copy(pct = it)) }, tr("日常百分比", "Everyday percent"), summary = tr("打开后 200+10% = 220，关闭是 200.1", "On: 200+10% = 220. Off: 200.1"))
                    }
                }
                item { Group(tr("语言", "Language")) { Pick(null, listOf("system" to tr("跟随系统", "System"), "zh" to "华文", "en" to "English"), s.lang, onLang) } }
                item {
                    Group(tr("外观方案", "Saved looks")) {
                        for (p in built) ArrowPreference(if (b.zh) p.zh else p.en, onClick = { set(p.look.copy(flow = l.flow, casio = l.casio, haptic = l.haptic, anim = l.anim), true); s.toast("已套用“${p.zh}”", "Applied “${p.en}”") })
                        for (p in s.presets) Row(Modifier.fillMaxWidth().clickable { set(p.look, true); s.toast("已套用“${p.name}”", "Applied “${p.name}”") }.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, Modifier.weight(1f), fontWeight = androidx.compose.ui.text.font.FontWeight.Medium); TextButton(tr("删除", "Delete"), { s.presets.remove(p); s.save() }, minHeight = 40.dp, insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp))
                        }
                        ArrowPreference(tr("保存现在的外观", "Save the current look"), summary = tr("包括按键位置", "Includes key positions"), onClick = onSave)
                    }
                }
                item { Group(tr("关于", "About")) { ArrowPreference(tr("开源授权", "Open-source licences"), summary = "Miucalc 2.0.2", onClick = onLicense) } }
            }
        }
    }
}

@Composable
private fun Dot(fill: Brush, ring: Color, name: String, on: Boolean, click: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = click).semantics { contentDescription = name; selected = on }.then(if (on) Modifier.border(2.5.dp, ring, CircleShape) else Modifier).padding(5.dp).background(fill, CircleShape))
}

/** 顶部预览：改什么马上看得到 */
@Composable
private fun Preview(b: Board, pal: Palette) {
    val l = b.s.look; val path = remember { Path() }; val ids = listOf("frac", "sqrt", "7", "8", "add", "eq"); val sample = remember { rowOf(listOf(Node(T.FRAC, "", listOf(chars("1"), chars("2"))), ch("+"), Node(T.SQRT, "", listOf(chars("8"))), ch("×"), ch("3"), Node(T.POW, "", listOf(chars("2"))))) }
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 6.dp), colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(color = if (pal.dark) Color(0xFF111111) else Color(0xFFEFEFF1))) {
        Column(Modifier.padding(14.dp)) {
            Spacer(Modifier.fillMaxWidth().height(66.dp).drawBehind {
                val g = drawContext.canvas.nativeCanvas; val w = size.width / density; val h = size.height / density; g.save(); g.scale(density, density)
                if (pal.casio) b.pen.rect(g, 0f, 0f, w, h, 12f, 0xFFC8D2BE.toInt()); val z = 27f * l.fs / 100; val x = lay(sample, z, b.pen); b.pen.draw(g, x, w - 10 - x.w, h / 2 + z * AXIS, pal.show, pal.showOp); g.restore()
            })
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(l.gap.dp)) { for (id in ids) Spacer(Modifier.weight(1f).height(40.dp).drawBehind { keyCap(b.pen, l, pal, id, true, 18f, path) }) }
        }
    }
}
