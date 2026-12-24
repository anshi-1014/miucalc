package io.github.anshi1014.miuicalc

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** 存下来的一张照片和它自己的设定。x、y 是多出来的部分往哪边靠（0 到 1），z 是放大几倍 */
data class Photo(val id: String, val blur: Int = 12, val dim: Int = 45, val x: Float = .5f, val y: Float = .5f, val z: Float = 1f) { val wall get() = "p:$id" }
/** 照片的两种大小：full 画在屏幕上，small 用来模糊 */
class Pic(val full: Bitmap) { val small = shrink(full, 480) }

private fun shrink(b: Bitmap, to: Int): Bitmap {
    var m = b; while (max(m.width, m.height) > to * 2) m = Bitmap.createScaledBitmap(m, max(1, m.width / 2), max(1, m.height / 2), true)
    val k = to / max(m.width, m.height).toFloat(); return if (k >= 1) m else Bitmap.createScaledBitmap(m, max(1, (m.width * k).roundToInt()), max(1, (m.height * k).roundToInt()), true)
}
/** 把照片柔化：缩到很小再一倍一倍放大。g 是模糊后每一格在屏幕上有多宽（dp），wide 是照片在屏幕上的宽度（dp） */
fun soften(p: Pic, blur: Int, wide: Float): Bitmap {
    if (blur <= 0) return p.full
    val w = (wide / (blur * .85f)).roundToInt().coerceAtLeast(3); if (w >= p.small.width) return p.small
    var m = p.small; while (m.width > w * 2) m = Bitmap.createScaledBitmap(m, m.width / 2, max(1, m.height / 2), true)
    m = Bitmap.createScaledBitmap(m, w, max(2, (w * p.small.height / p.small.width.toFloat()).roundToInt()), true)
    while (m.width < min(wide / 2, 260f)) m = Bitmap.createScaledBitmap(m, m.width * 2, m.height * 2, true)
    return m
}

/** 照片文件，只存在手机里 */
object Walls {
    const val MAX = 8
    private var last: Pair<String, Pic>? = null
    fun dir(c: Context) = File(c.filesDir, "walls").apply { mkdirs() }
    fun file(c: Context, id: String) = File(dir(c), "$id.jpg")
    fun hold(id: String, p: Pic) { last = id to p }
    @Synchronized fun load(c: Context, id: String): Pic? = last?.takeIf { it.first == id }?.second ?: try { BitmapFactory.decodeFile(file(c, id).path)?.let { Pic(it) }?.also { last = id to it } } catch (_: OutOfMemoryError) { null }
    fun write(c: Context, id: String, b: Bitmap): Boolean = try { file(c, id).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) } } catch (_: java.io.IOException) { false }
    fun drop(c: Context, id: String) { if (last?.first == id) last = null; file(c, id).delete() }
    fun thumb(c: Context, id: String): Bitmap? = BitmapFactory.decodeFile(file(c, id).path, BitmapFactory.Options().apply { inSampleSize = 2 })?.let { shrink(it, 480) }
}

/** 预设壁纸，全部用代码画，深浅色各一套。上半部留得比较素，算式才看得清 */
class Scenery(val id: String, val zh: String, val en: String) {
    companion object { val all = listOf(Scenery("spots", "光斑", "Spots"), Scenery("ocean", "海蓝", "Ocean"), Scenery("mint", "薄荷", "Mint"), Scenery("violet", "紫霞", "Violet"), Scenery("sunset", "日落", "Sunset"), Scenery("mono", "黑白灰", "Mono"), Scenery("accent", "纯色", "Solid")) }
}

/** 一张可以画出来的背景。fine 画在屏幕上，coarse 给玻璃取色 */
class Art(val id: String, val photo: Photo? = null, val fine: Bitmap? = null, val coarse: Bitmap? = null)

/** 现在该用哪张背景：玻璃样式没选过就用光斑，扁平样式没选过就是干净的底色 */
fun CalcState.wallId(x: Look = look, extra: Photo? = null): String { val w = x.wall; val ok = if (w.startsWith("p:")) w == extra?.wall || photos.any { it.wall == w } else Scenery.all.any { it.id == w }; return if (ok) w else if (x.isGlass) "spots" else "" }
fun artOf(id: String, photo: Photo?, pic: Pic?, screenDp: Offset): Art =
    if (photo == null || pic == null) Art(id) else { val s = pic.small; Art(id, photo, soften(pic, photo.blur, s.width * max(screenDp.x / s.width, screenDp.y / s.height) * photo.z), s) }

fun placed(p: Photo, iw: Int, ih: Int, w: Float, h: Float): RectF { val k = max(w / iw, h / ih) * p.z; val x = (w - iw * k) * p.x; val y = (h - ih * k) * p.y; return RectF(x, y, x + iw * k, y + ih * k) }

fun DrawScope.paintWall(a: Art, dark: Boolean, accent: Color, base: Color, coarse: Boolean = false, photo: Photo? = a.photo) {
    val b = if (coarse) a.coarse else a.fine
    if (b != null && photo != null) { drawRect(base); drawContext.canvas.nativeCanvas.drawBitmap(b, null, placed(photo, b.width, b.height, size.width, size.height), Paint(Paint.FILTER_BITMAP_FLAG)); drawRect(base, alpha = photo.dim / 100f) }
    else if (a.id.isEmpty() || a.id.startsWith("p:")) drawRect(base) else scenery(a.id, dark, accent)
}

private fun c(x: Long) = Color(0xFF000000 or x)
private fun Color.to(o: Color, k: Float) = Color(red + (o.red - red) * k, green + (o.green - green) * k, blue + (o.blue - blue) * k)

fun DrawScope.scenery(id: String, dark: Boolean, accent: Color) {
    val w = size.width; val h = size.height
    fun down(a: Color, b: Color, z: Color? = null) = drawRect(Brush.verticalGradient(listOfNotNull(a, b, z), 0f, h))
    fun slant(a: Color, b: Color) = drawRect(Brush.linearGradient(listOf(a, b), Offset.Zero, Offset(w, h)))
    fun blob(x: Float, y: Float, r: Float, k: Color, soft: Float = .75f) = drawCircle(Brush.linearGradient(listOf(k, k.copy(alpha = soft)), Offset(w * x, h * y - w * r), Offset(w * x, h * y + w * r)), w * r, Offset(w * x, h * y))
    /** 从 y 开始往下填满的波浪 */
    fun wave(y: Float, amp: Float, turns: Float, shift: Float, k: Color) { val p = Path(); p.moveTo(0f, h); for (i in 0..48) { val t = i / 48f; p.lineTo(w * t, h * y + w * amp * sin((t * turns + shift) * 6.2832f)) }; p.lineTo(w, h); p.close(); drawPath(p, k) }
    when (id) {
        "ocean" -> if (dark) { down(c(0x0C1A2C), c(0x0D2B4B)); blob(.80f, .47f, .17f, c(0x2F6C9E), .5f); wave(.56f, .045f, 1f, .1f, c(0x114B78)); wave(.70f, .05f, 1.1f, .55f, c(0x0E5C93)); wave(.85f, .04f, 1.3f, .2f, c(0x0A3F6C)) }
            else { down(c(0xF1F9FF), c(0xCBE7FF)); blob(.80f, .47f, .17f, c(0xFFE9B8), .7f); wave(.56f, .045f, 1f, .1f, c(0x9FD6F8)); wave(.70f, .05f, 1.1f, .55f, c(0x68B9F0)); wave(.85f, .04f, 1.3f, .2f, c(0x4699E0)) }
        "mint" -> if (dark) { slant(c(0x0D241F), c(0x0B3A31)); blob(.05f, .56f, .40f, c(0x14695A)); blob(.98f, .70f, .42f, c(0x1C8A66)); blob(.32f, .97f, .38f, c(0x2F6B34)) }
            else { slant(c(0xF1FCF7), c(0xCFF3E3)); blob(.05f, .56f, .40f, c(0x9CE6CB)); blob(.98f, .70f, .42f, c(0x63CFA8)); blob(.32f, .97f, .38f, c(0xBFE99B)) }
        "violet" -> { slant(if (dark) c(0x1D1233) else c(0xF8F1FF), if (dark) c(0x2B1950) else c(0xE4D7FF))
            fun band(y: Float, t: Float, k: Color) { val p = Path(); p.moveTo(0f, h * (y + .13f)); p.lineTo(w, h * (y - .07f)); p.lineTo(w, h * (y - .07f + t)); p.lineTo(0f, h * (y + .13f + t)); p.close(); drawPath(p, k) }
            if (dark) { band(.46f, .12f, c(0x57339F)); band(.64f, .13f, c(0x8A3180)); band(.84f, .14f, c(0x3D3199)) } else { band(.46f, .12f, c(0xCDB2FF)); band(.64f, .13f, c(0xF3B1E2)); band(.84f, .14f, c(0xA998FF)) } }
        "sunset" -> if (dark) { down(c(0x1F1430), c(0x54243F), c(0x7A3A33)); blob(.52f, .54f, .22f, c(0xA8487A), .8f); wave(.68f, .07f, .8f, .1f, c(0x5A2A55)); wave(.82f, .06f, 1.1f, .6f, c(0x351D48)) }
            else { down(c(0xFFF7EA), c(0xFFDCC4), c(0xF9B7B4)); blob(.52f, .54f, .22f, c(0xFFA08C), .8f); wave(.68f, .07f, .8f, .1f, c(0xE79AAF)); wave(.82f, .06f, 1.1f, .6f, c(0xA98AD0)) }
        "mono" -> { down(if (dark) c(0x18181A) else c(0xFAFAFB), if (dark) c(0x2E2F33) else c(0xDCDDE1)); for (i in 3 downTo 0) drawCircle(if (dark) c(0x8E9097) else c(0x8A8C93), w * (.16f + i * .2f), Offset(w * .82f, h * .72f), if (i % 2 == 0) .34f else .16f, Stroke(w * .1f)) }
        "accent" -> if (dark) slant(accent.to(Color.Black, .84f), accent.to(Color.Black, .60f)) else slant(accent.to(Color.White, .90f), accent.to(Color.White, .62f))
        else -> glassBackground(dark, accent)
    }
}
