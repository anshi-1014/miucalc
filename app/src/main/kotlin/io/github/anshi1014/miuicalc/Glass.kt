package io.github.anshi1014.miuicalc

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** KEY 按键：薄玻璃加阴影。PILL 顶部的小按钮。CARD 卡片：厚玻璃。SHEET 弹窗：厚玻璃，只有上面是圆角。RIM 只有边线 */
enum class Pane { KEY, PILL, CARD, SHEET, RIM }

/** 一套模糊好的背景，以及画玻璃要用的画笔。只在界面线程用 */
class GlassKit(thin: Bitmap, thick: Bitmap, size: IntSize, val dark: Boolean, private val d: Float) {
    private class Cut(b: Bitmap, val sx: Float, val sy: Float) { val shader = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).also { it.shader = shader } }
    private val thinCut = Cut(thin, size.width / thin.width.toFloat(), size.height / thin.height.toFloat()); private val thickCut = Cut(thick, size.width / thick.width.toFloat(), size.height / thick.height.toFloat())
    private val m = Matrix(); private val box = RectF()
    private fun white(a: Float) = ((a * 255).toInt() shl 24) or 0xFFFFFF
    private fun column(vararg s: Pair<Float, Float>) = LinearGradient(0f, 0f, 0f, 1f, IntArray(s.size) { white(s[it].second) }, FloatArray(s.size) { s[it].first }, Shader.TileMode.CLAMP)
    /** 下半部的亮光，和上下两边的反光 */
    private val glow = if (dark) column(0f to 0f, 1f to .06f) else column(0f to 0f, .25f to .04f, 1f to .5f)
    private val edge = if (dark) column(0f to .30f, .3f to .12f, .7f to .12f, 1f to .26f) else column(0f to .95f, .3f to .5f, .7f to .5f, 1f to .9f)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).also { it.shader = glow }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).also { it.shader = edge; it.style = Paint.Style.STROKE; it.strokeWidth = max(1f, .9f * d) }
    private val inner = Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = if (dark) white(.09f) else white(.6f) }
    private val shadePaint = Paint(Paint.FILTER_BITMAP_FLAG)

    /** 在 (0,0) 画一块 w×h 的玻璃；它左上角在背景的 (x, y)。inset 是放在另一块玻璃上，只盖一层白 */
    fun draw(c: android.graphics.Canvas, kind: Pane, x: Float, y: Float, w: Float, h: Float, r: Float, inset: Boolean = false) {
        if (w < 1 || h < 1) return
        val low = if (kind == Pane.SHEET) h + 2 * r else h; val q = min(r, min(w, low) / 2)
        if (inset) { if (kind != Pane.RIM) c.drawRoundRect(0f, 0f, w, low, q, q, inner) }
        else if (kind != Pane.RIM) {
            if (kind == Pane.KEY) { val s = min(SPREAD * d, h * .32f); box.set(-s, -s + 2 * d, w + s, h + s + 2 * d); c.drawBitmap(shade, null, box, shadePaint) }
            val cut = if (kind == Pane.CARD || kind == Pane.SHEET) thickCut else thinCut
            m.setScale(cut.sx, cut.sy); m.postTranslate(-x, -y); cut.shader.setLocalMatrix(m); c.drawRoundRect(0f, 0f, w, low, q, q, cut.paint)
        }
        m.setScale(1f, low)
        if (kind == Pane.KEY && !inset) { glow.setLocalMatrix(m); c.drawRoundRect(0f, 0f, w, low, q, q, glowPaint) }
        val e = edgePaint.strokeWidth / 2; edge.setLocalMatrix(m); c.drawRoundRect(e, e, w - e, low - e, q - e, q - e, edgePaint)
    }

    companion object {
        private const val SPREAD = 12f
        /** 一张模糊好的阴影，所有按键共用，按大小拉伸 */
        private val shade by lazy {
            val w = 50; val h = 42; val s = 8; val a = IntArray(w * h) { val x = it % w; val y = it / w; val dx = max(0f, max(s + 9 - x - .5f, x + .5f - (w - s - 9))); val dy = max(0f, max(s + 9 - y - .5f, y + .5f - (h - s - 9))); if (sqrt(dx * dx + dy * dy) < 9) 0xFFFFFF else 0 }
            val f = Frost.blur(a, w, h, 3.2f); Bitmap.createBitmap(IntArray(w * h) { ((f[it] and 255) * .13f).toInt() shl 24 }, w, h, Bitmap.Config.ARGB_8888)
        }

        /** 缩小、模糊、调色。换背景、主题色或深浅色时才算一次 */
        fun bake(look: Look, image: Bitmap?, dark: Boolean, base: Color, size: IntSize, density: Float): GlassKit {
            val w = (size.width / density / GRID).roundToInt().coerceIn(16, 240) / 2 * 2; val h = (size.height / density / GRID).roundToInt().coerceIn(16, 240) / 2 * 2
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); var own = 0f
            if (look.bg && image != null) {
                val k = max(w / image.width.toFloat(), h / image.height.toFloat()) * 1.08f; val iw = image.width * k; val ih = image.height * k; own = look.blur * .6f
                // 分两次缩小，细节多的照片才不会有杂点
                val near = if (k < .25f) Bitmap.createScaledBitmap(image, max(1, (iw * 4).toInt()), max(1, (ih * 4).toInt()), true) else image
                c.drawColor(base.toArgb()); c.drawBitmap(near, null, RectF((w - iw) / 2, (h - ih) / 2, (w + iw) / 2, (h + ih) / 2), Paint(Paint.FILTER_BITMAP_FLAG)); c.drawColor(base.copy(alpha = look.dim / 100f).toArgb())
            } else CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(b.asImageBitmap()), Size(w.toFloat(), h.toFloat())) { glassBackground(dark, Color(look.accent)) }
            val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
            val one = Frost.blur(px, w, h, sqrt(13f * 13f + own * own) / GRID); val two = Frost.blur(Frost.half(one, w, h), w / 2, h / 2, 24f / GRID / 2)
            fun bmp(a: IntArray, w: Int, h: Int) = Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888)
            return GlassKit(bmp(Frost.thin(one, dark), w, h), bmp(Frost.thick(two, dark), w / 2, h / 2), size, dark, density)
        }
        private const val GRID = 5f
    }
}

/** 一个有自己背景的画面。玻璃要知道自己在背景的哪个位置，才切得出对的一块 */
class Page(kit: State<GlassKit?>, val inset: Boolean = false, val tick: () -> Unit = {}) {
    val kit by kit
    var origin: LayoutCoordinates? = null
    /** 装在背景上 */
    val base = Modifier.onGloballyPositioned { origin = it }
    fun where(c: LayoutCoordinates?): Offset = if (c == null || !c.isAttached) Offset.Zero else origin?.takeIf { it.isAttached }?.localPositionOf(c, Offset.Zero) ?: c.positionInWindow()
}
val LocalPage = staticCompositionLocalOf<Page?> { null }

private data class PaneElement(val page: Page, val kind: Pane, val r: Dp, val pct: Int) : ModifierNodeElement<PaneNode>() {
    override fun create() = PaneNode(page, kind, r, pct)
    override fun update(node: PaneNode) { node.page = page; node.kind = kind; node.r = r; node.pct = pct; node.invalidateDraw() }
    override fun InspectorInfo.inspectableProperties() { name = "pane" }
}
private class PaneNode(var page: Page, var kind: Pane, var r: Dp, var pct: Int) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var me: LayoutCoordinates? = null; private var at = Offset.Unspecified
    // 位置在画之前就更新，所以滚动时玻璃里的背景不会慢一拍
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { me = coordinates; if (!page.inset && page.where(coordinates) != at) invalidateDraw() }
    override fun ContentDrawScope.draw() {
        page.tick(); at = page.where(me)
        page.kit?.draw(drawContext.canvas.nativeCanvas, kind, at.x, at.y, size.width, size.height, if (pct >= 0) min(size.width, size.height) / 2 * pct / 100f else r.toPx(), page.inset)
        drawContent()
    }
}
/** 在下面垫一块玻璃；扁平样式时什么都不做。圆角用 dp，或者用短边的百分比 */
@Composable
fun Modifier.pane(kind: Pane, r: Dp = 0.dp, pct: Int = -1): Modifier { val p = LocalPage.current; return if (p == null) this else this then PaneElement(p, kind, r, pct) }

/** 卡片：扁平时是 miuix 的卡片，玻璃时底下换成玻璃。玻璃自成一层，滚动时不用重画里面的字 */
@Composable
fun Panel(modifier: Modifier = Modifier, inside: PaddingValues = PaddingValues(0.dp), content: @Composable ColumnScope.() -> Unit) {
    if (LocalPage.current == null) return Card(modifier, insideMargin = inside, content = content)
    Box(modifier) {
        Spacer(Modifier.matchParentSize().graphicsLayer {}.pane(Pane.CARD, 16.dp))
        Card(Modifier.fillMaxWidth(), insideMargin = inside, colors = CardDefaults.defaultColors(color = Color.Transparent), content = content)
    }
}
/** 分段选择的颜色。wall 是直接放在背景上，底下另外垫玻璃 */
@Composable
fun tabColors(wall: Boolean = false) = LocalPage.current?.kit.let { k ->
    if (k == null) TabRowDefaults.tabRowColors() else TabRowDefaults.tabRowColors(backgroundColor = if (wall) Color.Transparent else if (k.dark) Color(0x14FFFFFF) else Color(0x12000000), selectedBackgroundColor = if (k.dark) Color(0x2EFFFFFF) else Color(0xE6FFFFFF))
}
/** 直接放在背景上的文字按钮 */
@Composable
fun wallButton(): TextButtonColors = if (LocalPage.current == null) ButtonDefaults.textButtonColors() else ButtonDefaults.textButtonColors(color = Color.Transparent)
/** 玻璃样式时用透明底，扁平时照旧 */
@Composable
fun clearIfGlass(c: Color) = if (LocalPage.current == null) c else Color.Transparent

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
