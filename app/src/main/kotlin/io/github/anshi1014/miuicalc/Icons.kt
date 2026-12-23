package io.github.anshi1014.miuicalc

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Recent
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

/** 顶部用 miuix 的图标，两个小记号自己画 */
object Icons {
    @Composable fun Back(): Painter = rememberSymbolPainter(MiuixIcons.Symbol.Back)
    @Composable fun Recent(): Painter = rememberSymbolPainter(MiuixIcons.Symbol.Recent)
    @Composable fun Settings(): Painter = rememberSymbolPainter(MiuixIcons.Symbol.Settings)
    private fun line(name: String, w: Float, h: Float, d: String, t: Float) = ImageVector.Builder(name, w.dp, h.dp, w, h).addPath(addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = t, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()
    val UpDown: ImageVector by lazy { line("updown", 10f, 16f, "M2 5.4L5 2.4L8 5.4 M2 10.6L5 13.6L8 10.6", 1.5f) }
    val Undo: ImageVector by lazy { line("undo", 24f, 24f, "M8.5 5L4 9.5L8.5 14 M4 9.5H14.5a5 5 0 0 1 0 10H9", 2f) }
    val Redo: ImageVector by lazy { line("redo", 24f, 24f, "M15.5 5L20 9.5L15.5 14 M20 9.5H9.5a5 5 0 0 0 0 10H15", 2f) }
    val Trash: ImageVector by lazy { line("trash", 24f, 24f, "M4.8 7h14.4 M9.4 7V4.6h5.2V7 M6.8 7l.8 12.4h8.8L17.2 7 M10.3 10.6v5.4 M13.7 10.6v5.4", 1.8f) }
    val Pin: ImageVector by lazy { line("pin", 24f, 24f, "M8.6 4h6.8 M9.8 4l-.6 6l-3 3.4h11.6l-3-3.4l-.6-6 M12 13.4v6.6", 1.8f) }
    val Unpin: ImageVector by lazy { line("unpin", 24f, 24f, "M8.6 4h6.8 M9.8 4l-.6 6l-3 3.4h11.6l-3-3.4l-.6-6 M12 13.4v6.6 M4 4.5l16 15", 1.8f) }
    val Plus: ImageVector by lazy { line("plus", 24f, 24f, "M12 5v14 M5 12h14", 2f) }
    val Check: ImageVector by lazy { line("check", 24f, 24f, "M4.5 12.5L10 18L19.5 7", 2.6f) }
}
