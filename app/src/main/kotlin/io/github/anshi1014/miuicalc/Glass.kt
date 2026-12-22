package io.github.anshi1014.miuicalc

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape

/** 真玻璃要安卓 13 以上；更旧的系统用半透明代替 */
val realGlass get() = Build.VERSION.SDK_INT >= 33

/** 玻璃样式要用到的东西。source 装在背景上，key 装在每个按键上 */
class GlassKit(val source: Modifier, val key: Modifier)

@Composable
fun rememberGlass(dark: Boolean, corner: Int, real: Boolean): GlassKit {
    val back: LayerBackdrop? = if (real && realGlass) rememberLayerBackdrop() else null
    // 圆角跟着按键大小走，和扁平样式的算法一样
    val shape = remember(corner) { CornerSize(corner / 2).let { GlassShape(it, it, it, it) } }
    val material = remember(dark) { GlassMaterials.puredThinGlass(dark) }; val style = remember(dark) { GlassDefaults.style(dark) }; val stroke = remember(dark) { GlassEdgeStrokes.forTheme(dark) }
    val key = Modifier.glassPanel(back, shape, style, material = material, stroke = stroke, shadow = if (back != null) GlassShadows.Regular else null, fallback = Modifier.clip(shape).background(if (dark) Color(0x2EFFFFFF) else Color(0x99FFFFFF)))
    return GlassKit(if (back != null) Modifier.layerBackdrop(back) else Modifier, key)
}

private fun Color.toward(o: Color, k: Float) = Color(red + (o.red - red) * k, green + (o.green - green) * k, blue + (o.blue - blue) * k)

/** 玻璃样式的预设背景，其中一块跟主题色 */
fun DrawScope.glassBackground(dark: Boolean, accent: Color) {
    val w = size.width; val h = size.height
    drawRect(Brush.linearGradient(if (dark) listOf(Color(0xFF35204A), Color(0xFF10304F)) else listOf(Color(0xFFFFE3CF), Color(0xFFC9DEFF)), Offset.Zero, Offset(w, h)))
    fun blob(x: Float, y: Float, r: Float, c: Color) = drawCircle(Brush.linearGradient(listOf(c, c.copy(alpha = .75f)), Offset(w * x, h * y - w * r), Offset(w * x, h * y + w * r)), w * r, Offset(w * x, h * y))
    blob(.86f, .40f, .33f, if (dark) accent.toward(Color.Black, .32f) else accent.toward(Color.White, .42f))
    blob(.14f, .66f, .30f, if (dark) Color(0xFF1A756E) else Color(0xFF9BE3D4))
    blob(.80f, .90f, .27f, if (dark) Color(0xFF5B3A9C) else Color(0xFFC2B2FF))
}
