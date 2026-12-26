package io.github.anshi1014.miuicalc

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 横屏和平板。宽度到 600dp 就算宽屏：函数键放到数字的左边，不用再上滑。
 * low 是手机横放，很宽但很矮；side 是宽比高大，内容和键盘可以左右放。
 */
class Shape(val w: Float, val h: Float) {
    val wide get() = w >= WIDE
    val low get() = wide && h < LOW
    val side get() = wide && w > h
    companion object { const val WIDE = 600f; const val LOW = 500f }
}
@Composable fun shapeNow(): Shape { val s = LocalWindowInfo.current.containerSize; val d = LocalDensity.current.density; return Shape(s.width / d, s.height / d) }
/** 避开左右两边的镜头和导航键。两边留一样多，画面才居中 */
@Composable fun Modifier.sides(): Modifier {
    val all = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal); val d = LocalDensity.current; val m = maxOf(all.getLeft(d, LayoutDirection.Ltr), all.getRight(d, LayoutDirection.Ltr))
    return padding(horizontal = with(d) { m.toDp() }).consumeWindowInsets(all)
}
/** 写在卡片上的主题色。液态玻璃很通透，底下可能刚好是同一个颜色，所以深色时提亮、浅色时压暗 */
@Composable fun vivid(): Color { val c = MiuixTheme.colorScheme.primary; val k = LocalPage.current?.kit; return if (k?.soaked != true) c else lerp(c, if (k.dark) Color.White else Color.Black, if (k.dark) .42f else .38f) }
