package io.github.anshi1014.miuicalc

import androidx.compose.foundation.layout.widthIn
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** 正在预览、还没确认的壁纸。fresh 是刚选的照片，确认了才存进手机 */
class Draft(val id: String, val photo: Photo? = null, val pic: Pic? = null, val fresh: Boolean = false)

/** 壁纸页：照片和预设，点一下先预览 */
@Composable
fun WallScreen(b: Board, dark: Boolean, accent: Color, onAdd: () -> Unit, onOpen: (String) -> Unit, onDrop: (Photo) -> Unit) {
    val s = b.s; val plain = LocalPage.current == null; val now = s.wallId(); val back = tr("返回", "Back"); val base = MiuixTheme.colorScheme.surface; val ctx = LocalContext.current; val ratio = if (b.H > 0) (b.W / b.H).coerceIn(.5f, .8f) else .5f
    Column(Modifier.fillMaxSize().pointerInput(Unit) {}.sides().statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp)) {
            IconButton({ b.showWall(false) }, Modifier.align(Alignment.CenterStart), minHeight = 46.dp, minWidth = 46.dp) { Icon(Icons.Back(), back, Modifier.size(25.dp)) }
            Text(tr("壁纸", "Wallpaper"), Modifier.align(Alignment.Center), fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 20.dp)) {
            SmallTitle(tr("我的照片", "My photos") + "  ${s.photos.size}/${Walls.MAX}")
            Grid(s.photos.size + 1) { i, m ->
                val p = s.photos.getOrNull(i)
                if (p == null) WallTile(m, ratio, tr("添加照片", "Add photo"), false, onAdd, paint = Modifier.pane(if (s.look.isGlass) Pane.KEY else Pane.CARD, 16.dp).drawBehind { if (plain) drawRect(if (dark) Color(0xFF242424) else Color.White) }) { Icon(Icons.Plus, null, Modifier.size(30.dp), MiuixTheme.colorScheme.primary) }
                else { val t by produceState<Bitmap?>(null, p.id) { value = withContext(Dispatchers.IO) { Walls.thumb(ctx, p.id) } }
                    WallTile(m, ratio, tr("照片", "Photo") + " ${i + 1}", now == p.wall, { onOpen(p.wall) }, { b.haptic(); onDrop(p) }, Modifier.drawBehind { val x = t; if (x != null) paintWall(Art(p.wall, p, x, x), dark, accent, base) else drawRect(base) }) }
            }
            if (s.photos.isNotEmpty()) Text(tr("长按照片可以删除。照片只存在这台手机里。", "Hold a photo to delete it. Photos stay on this phone."), Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 6.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 13.sp)
            SmallTitle(tr("预设", "Built in"))
            val list = (if (s.look.isGlass) emptyList() else listOf(Scenery("", "无", "None"))) + Scenery.all
            Grid(list.size) { i, m -> val x = list[i]; WallTile(m, ratio, tr(x.zh, x.en), now == x.id, { onOpen(x.id) }, paint = Modifier.drawBehind { paintWall(Art(x.id), dark, accent, base) }) }
        }
    }
}

@Composable
private fun Grid(n: Int, tile: @Composable (Int, Modifier) -> Unit) = Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    val k = shapeNow().let { if (it.wide) (it.w / 165).toInt().coerceIn(4, 7) else 3 }
    for (row in (0 until n).chunked(k)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { for (i in row) tile(i, Modifier.weight(1f)); repeat(k - row.size) { Spacer(Modifier.weight(1f)) } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WallTile(modifier: Modifier, ratio: Float, name: String, on: Boolean, click: () -> Unit, hold: (() -> Unit)? = null, paint: Modifier, inside: @Composable () -> Unit = {}) {
    val shape = RoundedCornerShape(16.dp); val drop = tr("删除", "Delete")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(ratio * 1.25f).clip(shape).then(paint).then(if (on) Modifier.border(3.dp, MiuixTheme.colorScheme.primary, shape) else Modifier.border(.8.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = .10f), shape))
            .combinedClickable(role = Role.Button, onLongClickLabel = drop.takeIf { hold != null }, onLongClick = hold, onClick = click).semantics { contentDescription = name; selected = on }, contentAlignment = Alignment.Center) { inside() }
        Text(name, Modifier.padding(top = 6.dp).clearAndSetSemantics {}, color = if (on) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface, fontSize = 13.sp, maxLines = 1)
    }
}

/** 全屏预览：照着现在的计算器画一次，按确认才套用 */
@Composable
fun WallPreview(b: Board, was: Palette, dark: Boolean, d: Draft, win: IntSize, dens: Float, onCancel: () -> Unit, onOk: (Photo?) -> Unit) {
    val l = b.s.look; val glass = l.isGlass || (l.frost && d.id.isNotEmpty())
    val phone = if (l.sys) sysAccent(LocalContext.current, was.dark) else null; val tint = remember(d, phone) { phone ?: (if (l.auto) toneOf(d.id, d.pic) else null) ?: l.accent }; val accent = Color(tint); val pal = remember(tint, was) { Palette(was.dark, was.casio, tint, inkOn(accent).toArgb()) }; val base = MiuixTheme.colorScheme.surface; val dp = Offset(win.width / dens, win.height / dens)
    var ph by remember(d) { mutableStateOf(d.photo) }; BackHandler(onBack = onCancel)
    val art = remember(d, ph?.blur) { artOf(d.id, ph, d.pic, dp) }
    val kit = remember(d) { mutableStateOf(if (glass) GlassKit.bake(art, dark, accent, base, win, dens, l) else null) }
    // 拖照片时玻璃在后台重算，只算最新的一次，手指不会被拖慢
    if (glass) LaunchedEffect(d) { snapshotFlow { ph to art }.conflate().collect { (p, a) -> if (p != null) kit.value = withContext(Dispatchers.Default) { GlassKit.bake(a, dark, accent, base, win, dens, l, p) } } }
    val page = remember(d) { Page(kit, tick = { b.frame; b.flow }) }; val look = if (!l.isGlass && d.id.isNotEmpty() && l.kop == 100) l.copy(kop = 70) else l
    Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().then(page.base).pointerInput(Unit) {}.drawBehind { paintWall(art, dark, accent, base, photo = ph) })
        CompositionLocalProvider(LocalPage provides page.takeIf { glass }) {
            Box(Modifier.fillMaxSize().clearAndSetSemantics {}) {
                Spacer(Modifier.fillMaxSize().drawBehind { b.frame; b.flow; keypad(b, look, pal, page.kit); show(b, pal) })
                TopBar(b, dark, {}, {}) {}
            }
            Spacer(Modifier.fillMaxSize().pointerInput(d) {
                if (d.pic == null) return@pointerInput
                detectTransformGestures { _, pan, zoom, _ ->
                    val p = ph ?: return@detectTransformGestures; val z = (p.z * zoom).coerceIn(1f, 4f); val f = d.pic.full
                    val k = max(size.width / f.width.toFloat(), size.height / f.height.toFloat()) * z; val rx = size.width - f.width * k; val ry = size.height - f.height * k
                    ph = p.copy(z = z, x = if (abs(rx) < 2) p.x else (p.x + pan.x / rx).coerceIn(0f, 1f), y = if (abs(ry) < 2) p.y else (p.y + pan.y / ry).coerceIn(0f, 1f))
                }
            }.pointerInput(Unit) {})
            if (d.pic != null) {
                Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp).pane(Pane.PILL, pct = 100).drawBehind { if (!glass) drawRoundRect(if (dark) Color(0xE6242424) else Color(0xE6FFFFFF), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2)) }) { Text(tr("拖动调整位置，双指缩放", "Drag to move, pinch to zoom"), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = 13.sp, textAlign = TextAlign.Center) }
            }
            Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 520.dp).navigationBarsPadding().padding(12.dp)) {
                Panel(Modifier.fillMaxWidth()) {
                    ph?.let { p ->
                        Slide(tr("模糊", "Blur"), 0..40, 1, p.blur, { "$it" }) { ph = p.copy(blur = it) }
                        Slide(tr("遮罩", "Dimming"), 0..90, 5, p.dim, { "$it%" }) { ph = p.copy(dim = it) }
                    }
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(tr("取消", "Cancel"), onCancel, Modifier.weight(1f)); TextButton(tr("确认", "Apply"), { onOk(ph) }, Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                    }
                }
            }
        }
    }
}

/** 只画不能按的键盘 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.keypad(b: Board, look: Look, pal: Palette, kit: GlassKit?) {
    val path = Path()
    for (c in b.cells) { if (c.pa < .05f || c.ph < 4) continue; val x = c.px * density; val y = c.py * density; val w = c.pw * density; val h = c.ph * density
        inset(x, y, size.width - x - w, size.height - y - h) { kit?.key(drawContext.canvas.nativeCanvas, x, y, size.width, size.height, min(size.width, size.height) / 2 * look.r / 100f, pal.wash(c.id), pal.dye(c.id)); keyCap(b.pen, look, pal, c.id, b.s.rules.deg, c.pf, path, glassy = kit != null && !kit.flat, round = kit != null, wet = kit?.soaked == true) }
    }
}
