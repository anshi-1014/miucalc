package io.github.anshi1014.miuicalc

import android.graphics.Paint
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** 画键盘和显示区用的颜色 */
class Palette(val dark: Boolean, val casio: Boolean, val accent: Int, val on: Int) {
    val num = if (casio && dark) 0xFF3A3B3F.toInt() else if (dark) 0xFF2A2A2C.toInt() else 0xFFFFFFFF.toInt()
    val fn = if (casio) (if (dark) 0xFF17181A.toInt() else 0xFF3B3E44.toInt()) else if (dark) 0xFF19191B.toInt() else 0xFFEAEAEC.toInt()
    val fnk = if (casio || dark) 0xFFEDEDED.toInt() else 0xFF1A1A1A.toInt()
    val ink = if (dark) 0xFFF2F2F2.toInt() else 0xFF000000.toInt()
    val show = if (casio) 0xFF18211A.toInt() else ink
    val showOp = if (casio) show else accent
    val err = if (casio) 0xFF8E1B0E.toInt() else if (dark) 0xFFFF7A66.toInt() else 0xFFD92E1A.toInt()
    val legend = if (dark) accent else shade(accent, .72f)
    val sub = if (dark) 0x80FFFFFF.toInt() else 0x70000000
    /** 液态玻璃的按键底色和它有多浓；0 是只用玻璃自己的颜色 */
    fun wash(id: String, active: Boolean = false): Int { val k = Keys.get(id).kind; return if (solid(k, active)) accent else if (k == Kind.FN) fn else 0 }
    fun dye(id: String, active: Boolean = false): Float { val k = Keys.get(id).kind; return if (solid(k, active)) .78f else if (k == Kind.FN) (if (casio) .6f else .42f) else 0f }
    private fun solid(k: Kind, active: Boolean) = k == Kind.EQ || active || (casio && k == Kind.AC)
    companion object { fun shade(c: Int, k: Float) = (0xFF shl 24) or (((c shr 16 and 255) * k).toInt() shl 16) or (((c shr 8 and 255) * k).toInt() shl 8) or ((c and 255) * k).toInt() }
}

private val faces = HashMap<String, Box>()
private var facesFor = ""
private fun faceBox(pen: Pen, look: Look, id: String, deg: Boolean): Box {
    val f = look.font + look.wt; if (facesFor != f) { faces.clear(); facesFor = f }
    val k = Keys.get(id); val c = if (id == "deg") listOf(ch(if (deg) "DEG" else "RAD")) else k.face
    return faces.getOrPut(if (id == "deg") "deg$deg" else id) { lay(rowOf(c), 100f * k.scale, pen, label = true) }
}

/** 画一个键帽，主界面、设置预览和选键面板共用。wet 是液态玻璃，颜色已经画在玻璃里；drip 是 iOS 那种，按下是变亮，不用再盖一层 */
fun DrawScope.keyCap(pen: Pen, look: Look, pal: Palette, id: String, deg: Boolean, fontDp: Float, path: Path, active: Boolean = false, glow: Float = 0f, flip: Float = 1f, dashed: Boolean = false, glassy: Boolean = false, round: Boolean = glassy, wet: Boolean = false, drip: Boolean = wet) {
    val k = Keys.get(id); val w = size.width; val h = size.height; if (w < 1 || h < 1) return
    val r = min(w, h) / 2 * look.r / 100f; if (!round) { path.rewind(); path.addSquircleRect(w, h, r) }
    // 玻璃样式用普通圆角：拖动时按键大小一直在变，普通圆角显卡直接画得出来
    fun fill(c: Color, a: Float) = if (round) drawRoundRect(c, cornerRadius = CornerRadius(r), alpha = a) else drawPath(path, c, alpha = a)
    val solid = k.kind == Kind.EQ || active || (pal.casio && k.kind == Kind.AC)
    val bg = if (solid) pal.accent else if (k.kind == Kind.FN) pal.fn else pal.num
    // 玻璃底已经画好了，这里只盖一层颜色
    val cover = if (wet) 0f else if (!glassy) (if (solid) .4f + .6f * look.kop / 100f else look.kop / 100f) else if (solid) .8f else if (k.kind == Kind.FN) (if (pal.casio) .6f else if (pal.dark) .35f else .3f) else 0f
    if (cover > 0) fill(Color(bg), cover)
    if (glow > .01f && !drip) fill(if (pal.dark || (pal.casio && k.kind == Kind.FN)) Color.White else Color.Black, .14f * glow.coerceIn(0f, 1f))
    if (dashed) { val s = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))); if (round) drawRoundRect(Color(pal.accent), cornerRadius = CornerRadius(r), alpha = .55f, style = s) else drawPath(path, Color(pal.accent), alpha = .55f, style = s) }
    val col = if (solid) pal.on else when (k.kind) { Kind.FN -> pal.fnk; Kind.OP -> if (pal.casio) pal.ink else pal.accent; Kind.AC -> pal.accent; else -> pal.ink }
    val g = drawContext.canvas.nativeCanvas; val a = flip.coerceIn(0f, 1f); val z = .6f + .4f * flip
    g.save(); g.translate(w / 2, h / 2)
    if (k.icon != null) { g.scale(density * z, density * z); pen.icon(g, k.icon, 0f, 0f, fontDp * 1.15f, col, a) }
    else { val b = faceBox(pen, look, id, deg); val m = min(fontDp / 100f * density, w * .86f / max(1f, b.w)) * z; g.scale(m, m); pen.draw(g, b, -b.w / 2, AXIS * 100 * k.scale, col, col, a) }
    g.restore()
}

@Composable
fun CalcScreen(b: Board, pal: Palette, onHistory: () -> Unit) {
    val s = b.s; val density = LocalDensity.current; val scope = rememberCoroutineScope(); var px by remember { mutableStateOf(IntSize.Zero) }
    val ins = WindowInsets.systemBars.union(WindowInsets.displayCutout); val it = (if (shapeNow().low) WindowInsets.displayCutout else ins).getTop(density) / density.density; val ib = ins.getBottom(density) / density.density; val il = ins.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr) / density.density; val ir = ins.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr) / density.density
    LaunchedEffect(px, it, ib, il, ir) { if (px.width > 0) b.resize(px.width / density.density, px.height / density.density, it, ib, max(il, ir), max(il, ir)) }
    LaunchedEffect(s.rev) { b.display(); while (true) { delay(540); if (!s.done && b.deck == 0) { b.blink = !b.blink; b.kick() } } }

    Box(Modifier.fillMaxSize().onSizeChanged { px = it }) {
        Box(
            Modifier.fillMaxSize()
                .pointerInput(b) {
                    awaitPointerEventScope {
                        val touches = HashMap<PointerId, Board.Touch>()
                        while (true) {
                            val e = awaitPointerEvent()
                            for (c in e.changes) {
                                val x = c.position.x / this@pointerInput.density; val y = c.position.y / this@pointerInput.density
                                if (c.changedToDown()) b.down(x, y, c.uptimeMillis, scope)?.let { t -> touches[c.id] = t }
                                else if (c.changedToUpIgnoreConsumed()) touches.remove(c.id)?.up(c.isConsumed)
                                else if (c.positionChangedIgnoreConsumed()) touches[c.id]?.move(x, y, c.uptimeMillis)
                                c.consume()
                            }
                        }
                    }
                }
                .drawBehind { b.frame; show(b, pal) },
        ) {
            val spoken = b.s.rev.let { s.err?.let { e -> if (b.zh) e.zh else e.en } ?: (toText(s.ed.root.c) + (s.form?.let { f -> " = " + toText(f.c) } ?: "")) }
            Spacer(Modifier.fillMaxWidth().height(200.dp).statusBarsPadding().padding(top = 56.dp).semantics { contentDescription = spoken; if (s.done) liveRegion = LiveRegionMode.Polite })
            for (c in b.cells) key(c.id) { KeyView(b, c, pal) }
            Tools(b, pal, onHistory)
            if (b.eggOn) { val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = Egg.SIZE * .84f } }; Spacer(Modifier.fillMaxSize().drawBehind { b.frame; egg(b, paint) }) }
        }
    }
}

/** 顶部一排：左右是计算器的按钮，中间切换计算和换算；编辑按键时换成编辑用的按钮 */
@Composable
fun TopBar(b: Board, dark: Boolean, onHistory: () -> Unit, onVars: () -> Unit, onReset: () -> Unit) {
    val s = b.s; val small = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    val sh = shapeNow(); BoxWithConstraints(Modifier.fillMaxWidth().sides().statusBarsPadding().padding(top = if (sh.low) 6.dp else 0.dp).height(if (sh.low) 48.dp else 56.dp).padding(horizontal = if (sh.wide && !sh.low) 20.dp else 12.dp)) {
        val room = maxWidth
        val conv = s.conv.editing
        if (s.editing || conv) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(tr("恢复默认", "Reset"), { if (conv) s.conv.reset() else onReset() }, Modifier.pane(Pane.PILL, 16.dp), colors = wallButton(), insideMargin = small, minHeight = 40.dp)
            Text(if (conv) tr("长按拖动，点按隐藏", "Hold to drag, tap to hide") else tr("拖动换位，点按更换", "Drag to move, tap to change"), Modifier.weight(1f).padding(horizontal = 8.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            TextButton(tr("完成", "Done"), { if (conv) s.conv.edit(false) else b.edit(false) }, colors = ButtonDefaults.textButtonColorsPrimary(), insideMargin = small, minHeight = 40.dp)
        } else {
            val on = !b.convOn; val fade = Modifier.graphicsLayer { b.flow; alpha = 1 - b.conv.v.coerceIn(0f, 1f) }
            val hist = tr("历史记录", "History"); val hasM = (s.vars["M"]?.f ?: 0.0) != 0.0; val vars = tr("变量", "Variables") + if (hasM) tr("，M 有数值", ", M is set") else ""; val set = tr("设置", "Settings")
            if (b.calcShown) Row(Modifier.align(Alignment.CenterStart).then(fade), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ b.haptic(); b.press("deg") }, Modifier.pane(Pane.PILL, pct = 100), enabled = on, backgroundColor = clearIfGlass(MiuixTheme.colorScheme.surfaceContainerHigh), minHeight = 34.dp, minWidth = 52.dp) { Text(if (s.rules.deg) "DEG" else "RAD", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                IconButton(onVars, Modifier.semantics { contentDescription = vars }, enabled = on, minHeight = 46.dp, minWidth = 46.dp) {
                    Box(contentAlignment = Alignment.Center) { Text("x", fontSize = 23.sp, fontStyle = FontStyle.Italic, fontFamily = FontFamily.Serif); if (hasM) Text("M", Modifier.offset(13.dp, (-8).dp), color = MiuixTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
            Box(Modifier.align(Alignment.Center)) { ModeSwitch(b, dark, (room - 208.dp).coerceIn(104.dp, 176.dp)) }
            Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                val away by animateFloatAsState(if (b.bar == 0f) 1f else 0f, tween(180), label = "history"); if (b.calcShown && away > .01f) { val lone = b.wide && b.roomy; IconButton(onHistory, fade.graphicsLayer { alpha = away }.then(if (lone) Modifier.pane(Pane.PILL, pct = 100) else Modifier), enabled = on && b.bar == 0f, backgroundColor = if (lone) clearIfGlass(MiuixTheme.colorScheme.surfaceContainerHigh) else Color.Transparent, minHeight = if (lone) TOOL.dp else 46.dp, minWidth = if (lone) TOOL.dp else 46.dp) { Icon(Icons.Recent(), hist, Modifier.size(if (lone) 20.dp else 25.dp)) }; if (lone) Spacer(Modifier.width(6.dp)) }
                IconButton({ b.showPage(true) }, minHeight = 46.dp, minWidth = 46.dp) { Icon(Icons.Settings(), set, Modifier.size(25.dp)) }
            }
        }
    }
}

/** 按键四周多留多少 */
private val EDGE = 15.dp
@Composable
private fun KeyView(b: Board, c: Cell, pal: Palette) {
    val page = LocalPage.current
    val path = remember { Path() }; val f = b.face(c.id); val k = Keys.all[f]!!; val name = if (b.zh) k.zh else k.en; val s = b.s
    val seen = remember(c) { { c.pa > .5f && !c.dead } }
    Box(
        Modifier.layout { m, _ ->
            c.rev; val o = EDGE.roundToPx(); val w = c.pw.dp.toPx().roundToInt(); val h = c.ph.dp.toPx().roundToInt(); val p = m.measure(Constraints.fixed(max(0, w) + 2 * o, max(0, h) + 2 * o))
            layout(w, h) { c.rev; b.drift; val q = c.press.v; val wet = b.liquid && !s.editing; p.placeWithLayer(c.px.dp.toPx().roundToInt() - o, (c.py + b.lift).dp.toPx().roundToInt() - o, if (c.held) 1f else if (wet && c.sink.v > .01f) .5f else 0f) { alpha = c.pa
                if (wet) { val z = q * swell(c.ph, c.sink.v); val u = min(c.pw, c.ph); scaleX = z + 5f / max(30f, c.ph) * kotlin.math.abs(c.ox.v) / 200f; scaleY = z + 5f / max(30f, c.ph) * kotlin.math.abs(c.oy.v) / 200f; if (u > 1) { translationX = tug(c.ox.v, u) * density; translationY = tug(c.oy.v, u) * density } }
                else { scaleX = q * Press.wide(c.pw, c.sink.v); scaleY = q * Press.tall(c.sink.v) }; compositingStrategy = if (b.cached && !s.editing && c.rest) CompositingStrategy.Offscreen else CompositingStrategy.ModulateAlpha } }
        }
            // 四周多留一圈，存成贴图时影子才不会被切掉
            .padding(EDGE)
            // 要放在 layout 后面，不然记下来的位置全是左上角
            .spot(pct = b.s.look.r, live = seen)
            .semantics { contentDescription = name; role = Role.Button; onClick { b.press(b.face(c.id)); true } }
            .drawBehind {
                c.rev; b.drift; if (c.pa < .01f || c.ph < 4) return@drawBehind
                val lg = Keys.all[c.id]!!.shift?.let { x -> Keys.all[x]!!.legend ?: Keys.all[x]!!.face[0].v }
                if (lg != null && b.lcd.v > .01f) { val g = drawContext.canvas.nativeCanvas; g.save(); g.scale(density, density); b.pen.label(g, lg, size.width / density / 2, -4f, 10.5f, pal.legend, b.lcd.v, Paint.Align.CENTER); g.restore() }
            }
            .drawBehind {
                c.rev; b.drift; if (c.pa < .01f || c.ph < 4) return@drawBehind
                val lit = c.id == "shift" && s.shift; page?.kit?.key(drawContext.canvas.nativeCanvas, c.px * density - b.conv.v * b.W * density, (c.py + b.lift) * density, size.width, size.height, min(size.width, size.height) / 2 * s.look.r / 100f, pal.wash(f, lit), pal.dye(f, lit), c.sink.v, c.tx * density, c.ty * density)
                keyCap(b.pen, s.look, pal, f, s.rules.deg, c.pf, path, c.id == "shift" && s.shift, c.glow.v, c.flip.v, s.editing, page != null && s.look.isGlass, page != null, page?.kit?.soaked == true, page?.kit?.wet != null)
            },
    )
}

/**
 * 按钮组：撤销和重做合成一颗，历史记录单独一颗圆的，放在显示区上面。
 * 宽屏放进顶部一排，历史记录在右上角。键盘展开时显示区要留给算式，撤销和重做就回到小横条左边，有得撤销才出现。
 */
@Composable
private fun Tools(b: Board, pal: Palette, onHistory: () -> Unit) {
    val s = b.s; val top = b.wide && b.roomy; val group = b.bar > 0f || top; val some = s.canUndo || s.canRedo
    val a by animateFloatAsState(if (group && !s.editing) 1f else 0f, tween(180), label = "group"); val m by animateFloatAsState(if (!group && !s.editing && some) 1f else 0f, tween(180), label = "undo"); val again by animateFloatAsState(if (!group && !s.editing && s.canRedo) 1f else 0f, label = "redo")
    if (m > .01f) { val on = !group && !s.editing; Row(Modifier.offset { b.flow; val k = b.lcd.v.coerceIn(0f, 1f); IntOffset(((10 + 6 * k) * density).roundToInt(), ((b.padTop - 5 + (b.insTop + 61 - b.padTop + 5) * k) * density).roundToInt()) }) {
        Mark(Icons.Undo, tr("撤销", "Undo"), s.canUndo && on, m, pal) { b.undo() }
        if (s.canRedo || again > .01f) Mark(Icons.Redo, tr("重做", "Redo"), s.canRedo && on, again, pal) { b.redo() }
    } }
    if (a > .01f) { val on = group && !s.editing; Row(Modifier.offset { b.flow; if (top) IntOffset(((b.insL + if (b.head < 55) 122 else 130) * density).roundToInt(), ((b.insTop + (b.head - TOOL) / 2 + if (b.head < 55) 3 else 0) * density).roundToInt()) else IntOffset((14 * density).roundToInt(), ((b.insTop + b.head) * density).roundToInt()) }.graphicsLayer { alpha = a }, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        val w = if (top) 43.dp else 47.dp; Bubble(listOf(Btn(rememberVectorPainter(Icons.Undo), tr("撤销", "Undo"), s.canUndo && on) { b.undo() }, Btn(rememberVectorPainter(Icons.Redo), tr("重做", "Redo"), s.canRedo && on) { b.redo() }), w)
        if (!top) Bubble(listOf(Btn(Icons.Recent(), tr("历史记录", "History"), on, false) { onHistory() }), TOOL.dp)
    } }
}
private const val TOOL = 36
private class Btn(val icon: androidx.compose.ui.graphics.painter.Painter, val name: String, val on: Boolean, val fade: Boolean = true, val act: () -> Unit)
/** 一颗玻璃，里面有一个或几个按钮。按哪一个，那一格稍微变暗，整颗一起往里收；iOS 玻璃是鼓起来 */
@Composable
private fun Bubble(tools: List<Btn>, w: androidx.compose.ui.unit.Dp) {
    val kit = LocalPage.current?.kit; val ios = kit?.wet != null; val dark = MiuixTheme.colorScheme.onBackground.red > .5f; val touch = remember(tools.size) { List(tools.size) { androidx.compose.foundation.interaction.MutableInteractionSource() } }
    val down = touch.map { it.collectIsPressedAsState().value }; val p = pressed(down.any { it }, ios)
    Row(Modifier.graphicsLayer { if (ios) { val z = swell(size.height / density, p.value); scaleX = z; scaleY = z } else { scaleX = Press.wide(size.width / density, p.value); scaleY = Press.tall(p.value) } }.spot(pct = 100).pane(Pane.PILL, pct = 100).clip(CircleShape).background(clearIfGlass(MiuixTheme.colorScheme.surfaceContainerHigh))) {
        tools.forEachIndexed { i, t ->
            val dim by animateFloatAsState(if (t.on || !t.fade) 1f else .3f, label = "dim"); val lit = pressed(down[i])
            Box(Modifier.size(w, TOOL.dp).drawBehind { if (lit.value > .01f) drawRect(if (dark || ios) Color.White else Color.Black, alpha = (if (ios) .22f else .1f) * lit.value) }.clickable(touch[i], null, enabled = t.on, role = Role.Button, onClick = t.act).then(if (t.on) Modifier.semantics { contentDescription = t.name } else Modifier), contentAlignment = Alignment.Center) { Icon(t.icon, null, Modifier.size(20.dp).graphicsLayer { alpha = dim }, MiuixTheme.colorScheme.onBackground) }
        }
    }
}
@Composable
private fun Mark(icon: androidx.compose.ui.graphics.vector.ImageVector, name: String, on: Boolean, a: Float, pal: Palette, click: () -> Unit) {
    val dim by animateFloatAsState(if (on) .62f else .22f, label = "dim")
    Box(Modifier.size(48.dp, 31.dp).graphicsLayer { alpha = a }.clip(CircleShape).clickable(enabled = on, role = Role.Button, onClick = click).then(if (on) Modifier.semantics { contentDescription = name } else Modifier), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), Color(if (pal.casio) pal.show else pal.ink).copy(alpha = dim)) }
}

private fun DrawScope.egg(b: Board, paint: Paint) {
    val e = b.egg ?: return; val g = drawContext.canvas.nativeCanvas; paint.alpha = (255 * e.a.coerceIn(0f, 1f)).toInt()
    g.save(); g.scale(density, density); g.translate(e.x, e.y); g.rotate(e.rot); g.drawText("😎", 0f, -(paint.ascent() + paint.descent()) / 2, paint); g.restore()
}

fun DrawScope.show(b: Board, pal: Palette) {
    val g = drawContext.canvas.nativeCanvas; val pen = b.pen; g.save(); g.scale(density, density); val top = b.roof; val lx = b.insL; val rx = b.W - b.insR
    if (b.lcd.v > .01f) { pen.rect(g, lx + 12f, top, rx - lx - 24, max(0f, b.padTop - top - 4), 18f, 0xFFB3BEA8.toInt(), b.lcd.v); pen.rect(g, lx + 13f, top + 2, rx - lx - 26, max(0f, b.padTop - top - 7), 17f, 0xFFC8D2BE.toInt(), b.lcd.v) }
    if (!b.s.look.isCasio && !b.s.editing && !b.wide) pen.rect(g, b.W / 2 - 20, b.padTop + 11, 40f, 4f, 2f, pal.sub, 1 - b.lcd.v)
    g.save(); val m = if (pal.casio) 16f else 0f; g.clipRect(lx + m, top - 6, rx - m, max(top, b.padTop)); g.translate(0f, b.padTop)
    b.scene.draw(g, pen, pal.show, pal.showOp, b.exprA.v, b.resA.v, b.anchor(0), b.anchor(1))
    if (b.errA.v > .01f) { val m2 = if (pal.casio) 28f else 24f; val al = b.s.look.rx; pen.label(g, b.errText, when (al) { "l" -> lx + m2; "c" -> (lx + rx) / 2; else -> rx - m2 }, b.errY + b.anchor(1), 16f, pal.err, b.errA.v, when (al) { "l" -> Paint.Align.LEFT; "c" -> Paint.Align.CENTER; else -> Paint.Align.RIGHT }) }
    if (!b.s.done && !b.s.editing && b.blink) pen.rect(g, b.cx.v - 1.1f, b.cy.v + b.anchor(0), 2.2f, b.chh.v, 1.1f, pal.showOp)
    g.restore(); g.restore()
}
