package io.github.anshi1014.miuicalc

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 桌面图标。id 空的是原本的；清单里每一款有一个入口，换图标就是换开哪一个 */
class Face(val id: String, val zh: String, val en: String, val bg: Int, val fg: Int) { val name get() = "io.github.anshi1014.miuicalc." + if (id.isEmpty()) "MainActivity" else "Icon" + id.replaceFirstChar { it.uppercase() } }
object Faces {
    /** 隐藏的那一款，触发过 1014 彩蛋才看得到 */
    const val HIDDEN = "egg"
    val all = listOf(
        Face("", "原本", "Original", R.color.ic_bg, R.drawable.ic_fg),
        Face("white", "白色", "White", R.drawable.ic_white_bg, R.drawable.ic_white_fg),
        Face("orange", "橙色", "Orange", R.drawable.ic_orange_bg, R.drawable.ic_orange_fg),
        Face("glass", "液态玻璃", "Liquid glass", R.drawable.ic_glass_bg, R.drawable.ic_glass_fg),
        Face("sea", "海平面", "Horizon", R.drawable.ic_sea_bg, R.drawable.ic_sea_fg),
        Face("aurora", "极光", "Aurora", R.drawable.ic_aurora_bg, R.drawable.ic_aurora_fg),
        Face("lcd", "液晶", "LCD", R.drawable.ic_lcd_bg, R.drawable.ic_lcd_fg),
        Face("paper", "方格纸", "Graph paper", R.drawable.ic_paper_bg, R.drawable.ic_paper_fg),
        Face("egg", "1014", "1014", R.drawable.ic_egg_bg, R.drawable.ic_egg_fg),
    )
    /**
     * 离开 App 时才真的换：正在用的时候换，有些桌面会把画面关掉。
     * 先开新的再关旧的，桌面上才不会有一刻一个入口都没有。
     */
    fun apply(c: Context, id: String) {
        val want = all.find { it.id == id } ?: all[0]; val pm = c.packageManager
        fun on(f: Face) = when (pm.getComponentEnabledSetting(ComponentName(c, f.name))) { PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true; PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false; else -> f.id.isEmpty() }
        fun set(f: Face, v: Boolean) { if (on(f) != v) pm.setComponentEnabledSetting(ComponentName(c, f.name), if (v) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP) }
        try { set(want, true); for (f in all) if (f !== want) set(f, false) } catch (_: Exception) {}
    }
}

/** 一排图标，左右滑着选 */
@Composable
fun IconPicker(b: Board) {
    val s = b.s; val row = rememberScrollState()
    Row(Modifier.fillMaxWidth().horizontalScroll(row).padding(horizontal = 8.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (f in Faces.all) if (f.id != Faces.HIDDEN || s.egged || s.icon == f.id) FaceDot(f, b.zh, s.icon == f.id) {
            if (s.icon != f.id) { b.haptic(); s.icon = f.id; s.save(); s.toast("回到桌面就会换好，有些手机要等几秒", "It changes when you go back to the home screen. This can take a few seconds.") }
        }
    }
}
@Composable
private fun FaceDot(f: Face, zh: Boolean, on: Boolean, click: () -> Unit) {
    val c = LocalContext.current; val back = remember(f) { c.getDrawable(f.bg) }; val front = remember(f) { c.getDrawable(f.fg) }; val shape = remember { Path() }; val ring = MiuixTheme.colorScheme.primary; val edge = MiuixTheme.colorScheme.onBackground.copy(alpha = .1f)
    val k by animateFloatAsState(if (on) 1f else 0f, if (Motion.on) spring(.7f, 700f) else snap(), label = "icon"); val name = if (zh) f.zh else f.en
    Column(Modifier.width(76.dp).clickable(remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = click).semantics(mergeDescendants = true) { contentDescription = if (zh) "图标 $name" else "$name icon"; selected = on }, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.size(66.dp).drawBehind {
            val g = drawContext.canvas.nativeCanvas; val w = size.width - 10.dp.toPx(); val o = 5.dp.toPx()
            translate(o, o) {
                shape.rewind(); shape.addSquircleRect(w, w, w * .3f)
                // 图标的画布比看得到的部分大一半，和桌面切的方法一样
                clipPath(shape) { fun put(d: Drawable?) { val m = (w / 4).toInt(); d?.setBounds(-m, -m, w.toInt() + m, w.toInt() + m); d?.draw(g) }; put(back); put(front) }
                drawPath(shape, edge, style = Stroke(density))
            }
            if (k > .01f) { val z = size.width - 2.5.dp.toPx() * (2 - k.coerceAtMost(1f)); val m = (size.width - z) / 2; translate(m, m) { shape.rewind(); shape.addSquircleRect(z, z, z * .3f); drawPath(shape, ring, k.coerceIn(0f, 1f), Stroke(2.5.dp.toPx())) } }
        })
        Text(name, Modifier.padding(top = 5.dp).clearAndSetSemantics {}, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (on) MiuixTheme.colorScheme.onBackground else MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}
