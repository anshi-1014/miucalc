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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.nativeCanvas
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
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** KEY 按键：薄玻璃加阴影。PILL 顶部的小按钮。CARD 卡片：厚玻璃。SHEET 弹窗：厚玻璃，只有上面是圆角。RIM 只有边线 */
enum class Pane { KEY, PILL, CARD, SHEET, RIM }

/** 一套模糊好的背景，以及画玻璃要用的画笔。只在界面线程用 */
/** flat 是扁平样式的高级材质：只有高斯模糊，没有边线、反光和阴影 */
class GlassKit(thin: Bitmap, thick: Bitmap, size: IntSize, val dark: Boolean, private val d: Float, val flat: Boolean = false, val wet: Wet? = null, val mx: Mx? = null) {
    /** 开着液态玻璃，不管哪一种。wet 只是 iOS 那种：水滴的手感只看它 */
    val soaked get() = wet != null || mx != null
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
    private val inner = Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = if (dark) white(if (soaked) .07f else .09f) else white(if (soaked) .38f else .6f) }
    private val shadePaint = Paint(Paint.FILTER_BITMAP_FLAG)

    /** 在 (0,0) 画一块 w×h 的玻璃；它左上角在背景的 (x, y)。inset 是放在另一块玻璃上，只盖一层白 */
    fun draw(c: android.graphics.Canvas, kind: Pane, x: Float, y: Float, w: Float, h: Float, r: Float, inset: Boolean = false, still: Boolean = false) {
        if (w < 1 || h < 1) return
        val low = if (kind == Pane.SHEET) h + 2 * r else h; val q = min(r, min(w, low) / 2)
        if (flat) {
            if (inset) { if (kind != Pane.RIM && kind != Pane.PILL) c.drawRoundRect(0f, 0f, w, low, q, q, inner) } else { val cut = if (kind == Pane.KEY) thinCut else thickCut; m.setScale(cut.sx, cut.sy); m.postTranslate(-x, -y); cut.shader.setLocalMatrix(m); c.drawRoundRect(0f, 0f, w, low, q, q, cut.paint) }
            return
        }
        val l = wet; val n = mx
        if (soaked && canLiquid && !inset && !still) {
            if (kind == Pane.KEY) { val s = min(SPREAD * d, h * .32f); box.set(-s, -s + 2 * d, w + s, h + s + 2 * d); c.drawBitmap(shade, null, box, shadePaint) }
            val big = kind == Pane.CARD || kind == Pane.SHEET; if (n != null) n.slab(c, x, y, w, low, q, big, kind == Pane.RIM) else l?.slab(c, x, y, w, low, q, big, kind == Pane.RIM)
            return
        }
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

    /** 卡片里面的底，没有边：给水滴滑块当背景。inset 是弹窗里的卡片，再盖一层白 */
    fun floor(c: android.graphics.Canvas, x: Float, y: Float, w: Float, h: Float, inset: Boolean) { if (w < 1 || h < 1) return; m.setScale(thickCut.sx, thickCut.sy); m.postTranslate(-x, -y); thickCut.shader.setLocalMatrix(m); c.drawRect(0f, 0f, w, h, thickCut.paint); if (inset) c.drawRect(0f, 0f, w, h, inner) }
    /** 按键：开了液态玻璃就用折射的那一种 */
    fun key(c: android.graphics.Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, tint: Int = 0, ta: Float = 0f, p: Float = 0f, tx: Float = 0f, ty: Float = 0f) {
        val l = wet; val n = mx; if (!soaked || !canLiquid) return draw(c, Pane.KEY, x, y, w, h, r); if (w < 1 || h < 1) return
        val s = min(SPREAD * d, h * .32f); box.set(-s, -s + 2 * d, w + s, h + s + 2 * d); c.drawBitmap(shade, null, box, shadePaint); if (n != null) n.draw(c, x, y, w, h, r, tint, ta) else l?.draw(c, x, y, w, h, r, tint, ta, p, tx, ty)
    }

    companion object {
        private const val SPREAD = 12f
        /** 一张模糊好的阴影，所有按键共用，按大小拉伸 */
        private val shade by lazy {
            val w = 50; val h = 42; val s = 8; val a = IntArray(w * h) { val x = it % w; val y = it / w; val dx = max(0f, max(s + 9 - x - .5f, x + .5f - (w - s - 9))); val dy = max(0f, max(s + 9 - y - .5f, y + .5f - (h - s - 9))); if (sqrt(dx * dx + dy * dy) < 9) 0xFFFFFF else 0 }
            val f = Frost.blur(a, w, h, 3.2f); Bitmap.createBitmap(IntArray(w * h) { ((f[it] and 255) * .13f).toInt() shl 24 }, w, h, Bitmap.Config.ARGB_8888)
        }

        private fun bmp(a: IntArray, w: Int, h: Int) = Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888)
        /** 缩小、模糊、调色。换背景、主题色、深浅色或模糊度时才算一次 */
        fun bake(art: Art, dark: Boolean, accent: Color, base: Color, size: IntSize, density: Float, look: Look, photo: Photo? = art.photo): GlassKit {
            fun paint(cell: Float, coarse: Boolean): Triple<IntArray, Int, Int> {
                val (w, h) = grid(size, density, cell); val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(b.asImageBitmap()), Size(w.toFloat(), h.toFloat())) { paintWall(art, dark, accent, base, coarse, photo) }
                val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h); return Triple(px, w, h)
            }
            val own = (photo?.blur ?: 0) * .6f; val cell = Frost.cell(sqrt(look.blur * look.blur + own * own)); val (px, w, h) = paint(cell, true)
            if (look.wet) { val c = Frost.cell(look.wetBlur.toFloat()); val (q, a, e) = paint(c, false); return clear(q, a, e, c, dark, size, density, look) }
            return cook(px, w, h, cell, dark, size, density, look, own)
        }
        /** 用截下来的画面做，给弹窗用。shot 一格是 GRID 的一半 */
        fun of(shot: Bitmap, dark: Boolean, size: IntSize, density: Float, look: Look): GlassKit {
            val px = IntArray(shot.width * shot.height); shot.getPixels(px, 0, shot.width, 0, 0, shot.width, shot.height)
            if (look.wet) return clear(px, shot.width, shot.height, GRID / 2, dark, size, density, look, true)
            return if (look.blur < 8) cook(px, shot.width, shot.height, GRID / 2, dark, size, density, look, 0f, true) else cook(Frost.half(px, shot.width, shot.height), shot.width / 2, shot.height / 2, GRID, dark, size, density, look, 0f, true)
        }
        fun grid(size: IntSize, density: Float, cell: Float = GRID) = Pair((size.width / density / cell).roundToInt().coerceIn(16, 720) / 2 * 2, (size.height / density / cell).roundToInt().coerceIn(16, 720) / 2 * 2)
        private fun cook(px: IntArray, w: Int, h: Int, cell: Float, dark: Boolean, size: IntSize, density: Float, look: Look, own: Float, sheet: Boolean = false): GlassKit {
            val s = look.blur.toFloat(); val one = Frost.blur(px, w, h, sqrt(s * s + own * own) / cell)
            if (!look.isGlass) return GlassKit(bmp(one, w, h), bmp(Frost.card(one, dark, sheet), w, h), size, dark, density, true)
            // 卡片上字多，模糊度调到很低时也留一点，字才看得清
            val two = Frost.blur(Frost.half(one, w, h), w / 2, h / 2, 24f * (s / 13f).coerceIn(.35f, 1.6f) / cell / 2)
            return GlassKit(bmp(Frost.thin(one, dark, look.clear), w, h), bmp(Frost.thick(two, dark, look.clear), w / 2, h / 2), size, dark, density)
        }
        /** 液态玻璃的一套：边缘折射用最清楚的那张，图标和小按钮模糊一点，卡片再多一点，都不掺灰 */
        private fun clear(px: IntArray, w: Int, h: Int, cell: Float, dark: Boolean, size: IntSize, density: Float, look: Look, sheet: Boolean = false): GlassKit {
            val b = look.wetBlur.toFloat(); val fine = bmp(Frost.blur(px, w, h, b / cell), w, h); val two = Frost.half(px, w, h); val small = cell * 2
            fun soft(s: Float) = Frost.clean(Frost.blur(two, w / 2, h / 2, s / small), dark, look.wetClear, sheet)
            val thin = bmp(soft(max(b * 1.2f, 2f)), w / 2, h / 2); val thick = bmp(soft(max(b * 1.8f, if (sheet) 18f else 7f)), w / 2, h / 2)
            if (canLiquid && look.wetKind == "miuix") {
                // 弹窗后面有字，要模糊得多一点；卡片比按键多一点点
                val far = Frost.blur(two, w / 2, h / 2, 34f / small); val soft = bmp(glaze(Frost.blur(two, w / 2, h / 2, max(b * 1.8f, if (sheet) 18f else 7f) / small), far, dark, look.wetClear, sheet), w / 2, h / 2)
                return GlassKit(thin, thick, size, dark, density, mx = Mx(if (sheet) bmp(Frost.blur(px, w, h, 18f / cell), w, h) else fine, soft, far, w / 2, h / 2, size, dark, density, look.wetBend, look.wetClear, look.shine))
            }
            return GlassKit(thin, thick, size, dark, density, wet = if (canLiquid) Wet(fine, thin, thick, size, dark, density, look.wetBend, look.wetClear, Frost.haze(dark, look.wetClear, sheet)) else null)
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

private data class PaneElement(val page: Page, val kind: Pane, val r: Dp, val pct: Int, val live: Live?) : ModifierNodeElement<PaneNode>() {
    override fun create() = PaneNode(page, kind, r, pct, live)
    override fun update(node: PaneNode) { node.page = page; node.kind = kind; node.r = r; node.pct = pct; node.live = live; node.invalidateDraw() }
    override fun InspectorInfo.inspectableProperties() { name = "pane" }
}
private class PaneNode(var page: Page, var kind: Pane, var r: Dp, var pct: Int, var live: Live?) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var me: LayoutCoordinates? = null; private var at = Offset.Unspecified
    // 位置在画之前就更新，所以滚动时玻璃里的背景不会慢一拍
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { me = coordinates; if (!page.inset && page.where(coordinates) != at) invalidateDraw() }
    override fun ContentDrawScope.draw() {
        page.tick(); at = page.where(me)
        val q = if (pct >= 0) min(size.width, size.height) / 2 * pct / 100f else r.toPx(); val l = live; val k = page.kit; val c = drawContext.canvas.nativeCanvas
        if (l != null && k?.soaked == true && !page.inset) k.key(c, at.x, at.y, size.width, size.height, q, l.tint, l.ta, l.sink.value, l.x, l.y) else k?.draw(c, kind, at.x, at.y, size.width, size.height, q, page.inset)
        drawContent()
    }
}
/** 在下面垫一块玻璃；扁平样式时什么都不做。圆角用 dp，或者用短边的百分比 */
@Composable
fun Modifier.pane(kind: Pane, r: Dp = 0.dp, pct: Int = -1, live: Live? = null): Modifier { val p = LocalPage.current; return if (p == null) this else this then PaneElement(p, kind, r, pct, live) }

/** 卡片：扁平时是 miuix 的卡片，玻璃时底下换成玻璃。玻璃自成一层，滚动时不用重画里面的字 */
@Composable
fun Panel(modifier: Modifier = Modifier, inside: PaddingValues = PaddingValues(0.dp), content: @Composable ColumnScope.() -> Unit) {
    // 扁平和玻璃用同一个结构：换样式时里面的滑块才不会从头来过
    val plain = LocalPage.current == null
    Box(modifier.spot(16.dp)) {
        Spacer(Modifier.matchParentSize().graphicsLayer {}.pane(Pane.CARD, 16.dp))
        Card(Modifier.fillMaxWidth(), insideMargin = inside, colors = if (plain) CardDefaults.defaultColors() else CardDefaults.defaultColors(color = Color.Transparent), content = content)
    }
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
    blob(.86f, .52f, .33f, if (dark) accent.toward(Color.Black, .32f) else accent.toward(Color.White, .42f))
    blob(.14f, .66f, .30f, if (dark) Color(0xFF1A756E) else Color(0xFF9BE3D4))
    blob(.80f, .90f, .27f, if (dark) Color(0xFF5B3A9C) else Color(0xFFC2B2FF))
}

/**
 * 盖在列表上面的标题栏：把底下滚过去的内容实时模糊（Android 12 以上）。
 * 先缩成四分之一再模糊，只有这一小条，所以不会拖慢滚动。on 是 0 到 1，列表在最上面时是 0，完全看不到。
 */
@androidx.annotation.RequiresApi(31)
@Composable
fun Modifier.haze(list: GraphicsLayer, base: Color, dark: Boolean, on: () -> Float): Modifier {
    val small = rememberGraphicsLayer(); val page = LocalPage.current
    return this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = on() }.drawBehind {
        if (on() <= 0f) return@drawBehind
        // 模糊会让边缘变透明，所以四周多画一圈，画上去时再裁掉
        val r = 24.dp.toPx() / SMALL; val m = (r * 2.4f).roundToInt(); val o = m * SMALL; val all = Size(size.width + 2 * o, size.height + 2 * o); small.renderEffect = BlurEffect(r, r, TileMode.Clamp)
        shot(small, IntSize((all.width / SMALL).roundToInt(), (all.height / SMALL).roundToInt())) {
            drawRect(base); scale(1 / SMALL, Offset.Zero) { translate(o, o) {
                page?.kit?.let { k -> translate(-o, -o) { k.draw(drawContext.canvas.nativeCanvas, if (k.flat) Pane.KEY else Pane.CARD, -o, -o, all.width, all.height, 0f, still = true) } }; drawLayer(list)
            } }
        }
        clipRect { translate(-o, -o) { scale(SMALL, Offset.Zero) { drawLayer(small) } } }
        drawRect(if (dark) Color(0x66000000) else Color(0x8CFFFFFF))
        val f = 18.dp.toPx(); drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - f, size.height), blendMode = BlendMode.DstIn)
    }
}
private const val SMALL = 4f

/** 把整个画面缩小截一张，给弹窗当底。旧系统截不到就返回 null */
suspend fun shoot(a: android.app.Activity, size: IntSize, density: Float): Bitmap? {
    if (android.os.Build.VERSION.SDK_INT < 26 || size.width < 1 || size.height < 1) return null
    val (w, h) = GlassKit.grid(size, density); val b = Bitmap.createBitmap(w * 2, h * 2, Bitmap.Config.ARGB_8888)
    return kotlinx.coroutines.withTimeoutOrNull(150) { kotlinx.coroutines.suspendCancellableCoroutine { c ->
        try { android.view.PixelCopy.request(a.window, b, { r -> if (c.isActive) c.resumeWith(Result.success(b.takeIf { r == android.view.PixelCopy.SUCCESS })) }, android.os.Handler(android.os.Looper.getMainLooper())) }
        catch (_: IllegalArgumentException) { if (c.isActive) c.resumeWith(Result.success(null)) }
    } }
}
