package io.github.anshi1014.miuicalc

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.ColorPicker
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import kotlin.math.abs
import kotlin.math.max

val LocalZh = staticCompositionLocalOf { true }
@Composable fun tr(zh: String, en: String) = if (LocalZh.current) zh else en

/** 清单里的 .MainActivity 是桌面图标的入口（可以换好几款），真正的画面在这里 */
class HomeActivity : ComponentActivity() {
    private lateinit var state: CalcState
    private lateinit var store: Store
    private lateinit var board: Board

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        state = CalcState(); store = Store(this)
        if (Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) state.look = state.look.copy(anim = false)
        store.load(state); state.update(); state.save = { store.save(state) }; state.conv.saveRates = { store.save(it) }
        board = Board(state, Pen()); board.open.snap(if (state.open) 1f else 0f)
        val view = window.decorView
        board.haptic = { if (state.look.haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
        board.thud = { if (state.look.haptic) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
        state.toast = { zh, en -> Toast.makeText(this, if (board.zh) zh else en, Toast.LENGTH_SHORT).show() }
        board.copy = { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("result", it)); state.toast("已复制 $it", "Copied $it") }
        // 系统换深浅色时会重做导航栏，那一下会说“没有导航栏”，键盘就掉下去再弹回来。等一秒半，还是没有才信
        var kept: androidx.core.view.WindowInsetsCompat? = null; var gone = 0L; var area = 0 to 0; val none = androidx.core.graphics.Insets.NONE; val bar = androidx.core.view.WindowInsetsCompat.Type.navigationBars()
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, now ->
            val old = kept; val t = android.os.SystemClock.uptimeMillis(); val size = v.rootView.width to v.rootView.height
            if (old != null && size == area && now.getInsets(bar) == none && old.getInsets(bar) != none) { if (gone == 0L) { gone = t; v.postDelayed({ androidx.core.view.ViewCompat.requestApplyInsets(v) }, 1520) }; if (t - gone < 1500) return@setOnApplyWindowInsetsListener old }
            gone = 0L; kept = now; area = size; now
        }
        // 安卓 11 以上还会另外送“导航栏正在收起”的动画，同样拦下来；画面里没有要跟着键盘走的东西
        androidx.core.view.ViewCompat.setWindowInsetsAnimationCallback(findViewById(android.R.id.content), object : androidx.core.view.WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_STOP) {
            override fun onProgress(insets: androidx.core.view.WindowInsetsCompat, running: MutableList<androidx.core.view.WindowInsetsAnimationCompat>) = insets
        })
        // 玻璃的底图比较花时间，先在后台算，跟画面同时准备
        val ready = Ready(); ready.boot(this, state)
        setContent { App(board, ready) { dark -> val st = if (dark) SystemBarStyle.dark(AColor.TRANSPARENT) else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT); enableEdgeToEdge(st, st) } }
    }
    override fun onStop() { super.onStop(); store.save(state); Faces.apply(this, state.icon) }
}

private fun mix(a: Color, b: Color, k: Float) = Color(a.red + (b.red - a.red) * k, a.green + (b.green - a.green) * k, a.blue + (b.blue - a.blue) * k)
private data class Feel(val clear: Int, val blur: Int, val wet: Int, val bend: Int)
private enum class Sheet { DROP, HISTORY, CLEAR, VARS, PICK, COLOR, SAVE, LICENSE, UNIT, DATE, ABOUT, UPDATE }

@Composable
private fun App(b: Board, ready: Ready, bars: (Boolean) -> Unit) {
    val s = b.s; val l = s.look; val night = isSystemInDarkTheme(); fun darkIn(x: Look) = if (x.theme == "system") night else x.theme == "dark"
    // 真正画出来的深浅色：系统切换时，先拍下旧画面才跟上
    val veil = remember { Veil() }; var aim by remember { mutableStateOf<Look?>(null) }; var dark by remember { mutableStateOf(darkIn(l)) }; val wantDark = darkIn(l)
    val conf = androidx.compose.ui.platform.LocalConfiguration.current; val zh = if (s.lang == "system") conf.locales[0].language == "zh" else s.lang == "zh"
    val ctx = androidx.compose.ui.platform.LocalContext.current; val wallId = s.wallId(); val photo = s.photos.find { it.wall == wallId }; val pic = remember(photo?.id) { photo?.let { Walls.load(ctx, it.id) } }
    val tone = remember(wallId, pic) { toneOf(wallId, pic) }; val accent = (if (l.sys) sysAccent(ctx, dark) else null) ?: if (l.auto && tone != null) tone else l.accent
    val ac = Color(accent); val on = inkOn(ac)
    b.zh = zh; Motion.on = l.anim; Motion.speed = l.speed / 100f; Motion.bounce = l.bounce / 100f; b.pen.font(l.font, l.wt)
    LaunchedEffect(dark) { bars(dark) }
    val mat = l.isGlass || (l.frost && wallId.isNotEmpty())     // 画面上有模糊的底
    val g = mat     // 玻璃样式的按钮底、分隔线改成半透明，才透得出底下的玻璃
    val theme = remember(accent, dark, g) {
        val soft = mix(ac, if (dark) Color(0xFF242424) else Color.White, if (dark) .65f else .7f); val tint = mix(ac, if (dark) Color(0xFF242424) else Color.White, if (dark) .8f else .9f)
        ThemeController(
            if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
            lightColors = lightColorScheme(primary = ac, onPrimary = on, primaryVariant = ac, disabledPrimary = soft, disabledPrimaryButton = soft, disabledPrimarySlider = soft, primaryContainer = ac, onPrimaryContainer = on, tertiaryContainer = tint, onTertiaryContainer = ac, tertiaryContainerVariant = tint, sliderKeyPointForeground = soft, secondary = if (g) Color(0x26000000) else Color(0xFFE6E6E6), secondaryVariant = if (g) Color(0x14000000) else Color(0xFFF0F0F0), secondaryContainer = if (g) Color(0x12000000) else Color(0xFFF0F0F0), dividerLine = if (g) Color(0x17000000) else Color(0xFFE0E0E0), onBackgroundVariant = if (g) Color(0x99000000) else Color(0xFF8C93B0)),
            darkColors = darkColorScheme(primary = ac, onPrimary = on, primaryVariant = ac, disabledPrimary = soft, disabledPrimaryButton = soft, disabledPrimarySlider = soft, primaryContainer = ac, onPrimaryContainer = on, tertiaryContainer = tint, onTertiaryContainer = ac, tertiaryContainerVariant = tint, sliderKeyPointForeground = soft, secondary = if (g) Color(0x38FFFFFF) else Color(0xFF505050), secondaryVariant = if (g) Color(0x1FFFFFFF) else Color(0xFF434343), secondaryContainer = if (g) Color(0x1FFFFFFF) else Color(0xFF434343), dividerLine = if (g) Color(0x1FFFFFFF) else Color(0xFF393939), onBackgroundVariant = if (g) Color(0xA6FFFFFF) else Color(0xFF787E96)),
        )
    }
    val pal = remember(accent, dark, l.layout) { Palette(dark, l.isCasio, accent, on.toArgb()) }

    LaunchedEffect(b) { for (x in b.wake) { var last = 0L; var go = true; while (go) withFrameNanos { now -> val dt = if (last == 0L) .016f else ((now - last) / 1e9f).coerceIn(.001f, .034f); last = now; go = b.tick(dt) } } }

    val scope = rememberCoroutineScope(); var draft by remember { mutableStateOf<Draft?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val pic = withContext(Dispatchers.IO) { try { loadImage(ctx, uri)?.let { Pic(it) } } catch (_: Exception) { null } catch (_: OutOfMemoryError) { null } }
            if (pic == null) s.toast("这张图片打不开，换一张试试", "Couldn't open that image. Try another one.") else { val p = Photo(java.lang.Long.toString(System.currentTimeMillis(), 36)); draft = Draft(p.wall, p, pic, true) }
        }
    }
    fun preview(id: String) { val p = s.photos.find { it.wall == id }; val pic = p?.let { Walls.load(ctx, it.id) }; if (p != null && pic == null) s.toast("这张照片读不到了", "This photo can't be read") else draft = Draft(id, p, pic) }

    var sheet by remember { mutableStateOf(Sheet.HISTORY) }; var sheetOn by remember { mutableStateOf(false) }; var picking by remember { mutableStateOf("") }; var side by remember { mutableStateOf(0) }; var dropping by remember { mutableStateOf<Photo?>(null) }
    val win = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize; val dens = androidx.compose.ui.platform.LocalDensity.current.density
    // 弹窗打开前把画面截一张，模糊一次当底；之后不用再算
    val soft = l.isGlass || l.frost; val behind = remember { mutableStateOf<GlassKit?>(null) }; var opening by remember { mutableStateOf(false) }; LaunchedEffect(dark, l.skin, l.frost, l.blur, win) { behind.value = null }
    fun open(x: Sheet) {
        if (sheetOn || !soft) { sheet = x; sheetOn = true; return }; if (opening) return; opening = true
        scope.launch { try { val shot = shoot(ctx as android.app.Activity, win, dens); behind.value = if (shot == null) null else withContext(Dispatchers.Default) { GlassKit.of(shot, dark, win, dens, s.look) }; sheet = x; sheetOn = true } finally { opening = false } }
    }
    b.pickKey = { id -> if (id in Keys.core) s.toast("基本键只能换位置，不能换成别的", "Basic keys can be moved but not replaced") else { picking = id; open(Sheet.PICK) } }
    // 控件马上跟着 aim 动；画面等新的玻璃在后台算好才换。还没换又选了别的，就直接改成最新的
    val nightNow = rememberUpdatedState(night); val first = remember { ArrayList<() -> Unit>() }; val todo = remember { ArrayList<() -> Unit>() }; val job = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }; veil.sheet = androidx.compose.ui.graphics.rememberGraphicsLayer()
    fun darkOf(x: Look) = if (x.theme == "system") nightNow.value else x.theme == "dark"
    fun land() { val x = aim ?: s.look; aim = null; val jobs = todo.toList(); todo.clear(); first.forEach { it() }; first.clear(); s.applyLook(x); dark = darkOf(x); jobs.forEach { it() } }
    fun shift(how: Veil.Kind, ph: Photo? = null, pi: Pic? = null) {
        job[0]?.cancel(); if (!Veil.can) { land(); return }; val from = veil.at
        job[0] = scope.launch {
            val x = aim ?: s.look; val id = s.wallId(x, ph); val p = ph ?: s.photos.find { it.wall == id }; val c = pi ?: p?.let { Walls.load(ctx, it.id) }; val dk = darkOf(x); val t = toneOf(id, c); val a = (if (x.sys) sysAccent(ctx, dk) else null) ?: if (x.auto && t != null) t else x.accent
            if (win.width > 0 && win.height > 0) ready.make(id, p, c, win, dens, dk, a, x)
            veil.settle()
            veil.shift(scope, ctx as? android.app.Activity, win, how, from, b.deck) { land() }
        }
    }
    LaunchedEffect(wantDark) { if (darkOf(aim ?: s.look) != dark) shift(Veil.Kind.LAYERS) }
    val set = { x: Look, flip: Boolean ->
        val o = s.look; val layers = x.skin != o.skin || x.wet != o.wet || x.frost != o.frost || x.wall != o.wall || darkOf(x) != dark
        aim = x; todo.add { if (flip) b.arrange(true) else { b.display(); b.kick() } }; if (layers) shift(Veil.Kind.LAYERS) else if (x.accent != o.accent || x.auto != o.auto || x.sys != o.sys) shift(Veil.Kind.SPREAD) else { job[0]?.cancel(); land() }
    }
    fun useWall(d: Draft, p: Photo?) {
        val id = if (s.look.isGlass && d.id == "spots") "" else d.id
        val go = {
            val o = aim ?: s.look; val k = o.kop; aim = o.copy(wall = id, kop = if (o.isGlass) k else if (id.isEmpty()) (if (k == 70) 100 else k) else if (k == 100) 70 else k)
            first.add { if (p != null) { val i = s.photos.indexOfFirst { it.id == p.id }; if (i >= 0) s.photos[i] = p else s.photos.add(p); Walls.hold(p.id, d.pic!!) }; draft = null }; shift(Veil.Kind.SPREAD, p, d.pic)
        }
        if (!d.fresh) go() else scope.launch { if (withContext(Dispatchers.IO) { Walls.write(ctx, p!!.id, d.pic!!.full) }) go() else s.toast("手机空间不够，存不下这张照片", "Not enough space to save this photo") }
    }
    // 过渡时选项先不动，等画面变完再展开或收起，字才不会叠在一起
    var calm by remember { mutableStateOf(l) }; LaunchedEffect(l, veil.on) { if (!veil.on) calm = l }
    LaunchedEffect(l.font, l.wt, l.fs) { b.display() }

    val shape = shapeNow()
    BackHandler(b.wallOn || b.pageShown && b.pageOpen || s.editing || b.toolOn || b.convOn || s.conv.editing || (s.open && !l.isCasio && !shape.wide)) { veil.hurry(); if (b.wallOn) b.showWall(false) else if (b.pageOpen) b.showPage(false) else if (b.toolOn) b.showTool(false) else if (s.conv.editing) s.conv.edit(false) else if (b.convOn) b.showConv(false) else if (s.editing) b.edit(false) else b.setOpen(false) }

    // 手机横放很矮，把状态栏收起来，从边缘滑一下会暂时出来
    val window = (ctx as? android.app.Activity)?.window
    LaunchedEffect(shape.low) { if (window != null) androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).run { systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; if (shape.low) hide(androidx.core.view.WindowInsetsCompat.Type.statusBars()) else show(androidx.core.view.WindowInsetsCompat.Type.statusBars()) } }

    // 自动检查更新：每天最多一次，查不到就算了
    val ver = remember { version(ctx) }
    LaunchedEffect(Unit) {
        s.found?.let { if (!Updates.newer(it.version, ver)) s.found = null }
        if (s.auto && System.currentTimeMillis() - s.checked !in 0 until Updates.DAY) try { val r = Updates.latest(ver); s.checked = System.currentTimeMillis(); s.found = r.takeIf { Updates.newer(it.version, ver) }; s.save() } catch (_: java.io.IOException) {}
    }
    // 玻璃的底图：每个有自己背景的画面都用同一张，弹窗里的卡片只盖一层白
    val base = if (dark) Color.Black else Color(0xFFF7F7F7)
    val artKey = listOf(wallId, photo, win, dens); val art = remember(wallId, photo, pic, win, dens) { ready.art(artKey) ?: artOf(wallId, photo, pic, screenOf(win, dens)) }
    val feel = Feel(l.clear, l.blur, l.blurLiquid, l.bend); val want = rememberUpdatedState(l)
    val made = remember(g, dark, win, dens, art, accent, l.isGlass, l.wet) { mutableStateOf(if (g && win.width > 0 && win.height > 0) ready.kit(listOf(artKey, dark, accent, l.isGlass, l.wet, feel)) ?: GlassKit.bake(art, dark, ac, base, win, dens, l) else null) to feel }
    // 拉模糊度这些滑杆时在后台重算，只算最新的一次，手指不会被拖慢
    LaunchedEffect(made) { var had = made.second; androidx.compose.runtime.snapshotFlow { want.value }.conflate().collect { x -> val f = Feel(x.clear, x.blur, x.blurLiquid, x.bend); if (f != had && made.first.value != null) { had = f; made.first.value = withContext(Dispatchers.Default) { GlassKit.bake(art, dark, ac, base, win, dens, x) } } } }
    val kitNow = rememberUpdatedState(made.first.value); b.liquid = l.wet; val home = remember { Page(kitNow, tick = { b.drift }) }; val toolPage = remember { Page(kitNow) }; val setPage = remember { Page(kitNow) }; val wallPage = remember { Page(kitNow) }; val sheetKit = remember { androidx.compose.runtime.derivedStateOf { behind.value ?: kitNow.value } }; val sheetPage = remember { Page(sheetKit) }; val inSheet = remember { Page(sheetKit, inset = true) }; val gs = sheetKit.value != null

    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    CompositionLocalProvider(LocalZh provides zh, LocalVeil provides veil) {
        MiuixTheme(theme) {
            // 手机横放时状态栏收起来了，弹窗打开时它会暂时出现，画面不要跟着往下跳
            Box(Modifier.fillMaxSize().pointerInput(Unit) { var from = androidx.compose.ui.geometry.Offset.Zero; awaitPointerEventScope { while (true) { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); e.changes.firstOrNull { it.pressed || it.previousPressed }?.let { c ->
                veil.at = c.position; veil.finger = e.changes.any { it.pressed }; if (veil.on) { if (!c.previousPressed) { if (!veil.alive(c.position)) veil.hurry() } else if (abs(c.position.y - from.y) > viewConfiguration.touchSlop && abs(c.position.y - from.y) > abs(c.position.x - from.x)) veil.hurry() }; if (!c.previousPressed) from = c.position
            } } } }.background(MiuixTheme.colorScheme.surface).then(if (shape.low) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)) {
                Box(Modifier.fillMaxSize().filmed(veil)) {
                // 被别的画面完全盖住时就不画，过渡时省下来
                Box(Modifier.fillMaxSize().then(if (b.toolOn) Modifier.clearAndSetSemantics {} else Modifier).graphicsLayer { b.flow; val v = minOf(b.page.v, b.tool.v).coerceIn(0f, 1f); translationX = -(1 - v) * .24f * size.width; alpha = if (v < .0005f) 0f else 1f }) {
                    Backdrop(art, dark, ac, base, home.base)
                    CompositionLocalProvider(LocalPage provides home.takeIf { g }) {
                    Box(Modifier.fillMaxSize().graphicsLayer { b.flow; translationX = -b.conv.v * size.width }) { CalcScreen(b, pal) }
                    if (b.convShown) Box(Modifier.fillMaxSize().graphicsLayer { b.flow; translationX = (1 - b.conv.v) * size.width }) { CompositionLocalProvider(LocalDeck provides 1) { ConvertHome(b) } }
                    TopBar(b, dark, { open(Sheet.HISTORY) }, { open(Sheet.VARS) }) { s.applyLook(l.withKeys(if (l.isCasio) Keys.casio else Keys.flow)); b.arrange(true) }
                    s.found?.let { r -> if (r.version != s.skip && !b.convOn && !s.editing && !s.conv.editing) UpdateHint(r, { open(Sheet.UPDATE) }) { s.skip = r.version; s.found = null; s.save() } }
                    }
                }
                if (b.toolShown) Box(Modifier.fillMaxSize().graphicsLayer { b.flow; translationX = b.tool.v.coerceAtLeast(0f) * size.width }) {
                    Backdrop(art, dark, ac, base, toolPage.base); CompositionLocalProvider(LocalDeck provides 2, LocalPage provides toolPage.takeIf { g }) { ToolScreen(b, pal, { side = it; open(Sheet.UNIT) }) { s.conv.picking = it; open(Sheet.DATE) } }
                }
                if (b.pageShown) Box(Modifier.fillMaxSize().graphicsLayer { b.flow; translationX = (b.page.v.coerceAtLeast(0f) - (1 - b.wall.v.coerceIn(0f, 1f)) * .24f) * size.width; alpha = if (b.wallOn && b.wall.v < .0005f) 0f else 1f }) {
                    if (g) Backdrop(art, dark, ac, base, setPage.base)
                    CompositionLocalProvider(LocalDeck provides 3, LocalPage provides setPage.takeIf { g }) { SettingsScreen(b, pal, tone, calm, aim ?: l, set, { open(Sheet.COLOR) }, { open(Sheet.SAVE) }, { s.lang = it; s.save() }) { open(Sheet.ABOUT) } }
                }
                if (b.wallShown) Box(Modifier.fillMaxSize().graphicsLayer { b.flow; translationX = b.wall.v.coerceAtLeast(0f) * size.width }) {
                    if (g) Backdrop(art, dark, ac, base, wallPage.base) else Spacer(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface))
                    CompositionLocalProvider(LocalDeck provides 4, LocalPage provides wallPage.takeIf { g }) {
                        WallScreen(b, dark, ac, { if (s.photos.size >= Walls.MAX) s.toast("最多存 ${Walls.MAX} 张，长按照片可以删除", "You can keep up to ${Walls.MAX}. Hold a photo to delete it.") else picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, { preview(it) }) { dropping = it; open(Sheet.DROP) }
                    }
                }
                val shown = remember { mutableStateOf<Draft?>(null) }; if (draft != null) shown.value = draft
                AnimatedVisibility(draft != null, enter = fadeIn() + scaleIn(initialScale = .94f), exit = if (veil.on) androidx.compose.animation.ExitTransition.None else fadeOut()) { shown.value?.let { d -> WallPreview(b, pal, dark, d, win, dens, { draft = null }) { useWall(d, it) } } }
                }
                VeilView(veil)
                val title = when (sheet) { Sheet.DROP -> tr("删除这张照片？", "Delete this photo?"); Sheet.HISTORY -> tr("历史记录", "History"); Sheet.CLEAR -> tr("清空历史记录？", "Clear history?"); Sheet.VARS -> tr("变量", "Variables"); Sheet.PICK -> tr("换成哪个键", "Replace with"); Sheet.COLOR -> tr("自定义主题色", "Custom theme colour"); Sheet.SAVE -> tr("保存外观方案", "Save this look"); Sheet.LICENSE -> tr("开源授权", "Open-source licences"); Sheet.ABOUT -> tr("关于", "About"); Sheet.UPDATE -> tr("有新版本", "Update available"); Sheet.UNIT -> if (s.conv.tool == "money") tr("选择货币", "Choose currencies") else tr("选择单位", "Choose a unit"); Sheet.DATE -> if (s.conv.picking == 0) tr("开始日期", "Start date") else tr("结束日期", "End date") }
                CompositionLocalProvider(LocalDeck provides 9, LocalPage provides sheetPage.takeIf { gs }) { WindowBottomSheet(show = sheetOn, modifier = Modifier.pane(Pane.SHEET, 28.dp), title = title, backgroundColor = clearIfGlass(MiuixTheme.colorScheme.surface), insideMargin = androidx.compose.ui.unit.DpSize(12.dp, 0.dp), onDismissRequest = { sheetOn = false }) {
                    val close = { sheetOn = false }
                    CompositionLocalProvider(LocalPage provides inSheet.takeIf { gs }) { Column(Modifier.fillMaxWidth().then(if (shape.low) Modifier.heightIn(max = (shape.h - 96).dp).verticalScroll(androidx.compose.runtime.key(sheet) { androidx.compose.foundation.rememberScrollState() }) else Modifier).padding(bottom = if (navBar > 0.dp) navBar + 8.dp else 16.dp)) {     // 横放时很矮，放不下就滚动
                        when (sheet) { Sheet.DROP -> Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(tr("取消", "Cancel"), close, Modifier.weight(1f)); TextButton(tr("删除", "Delete"), { dropping?.let { p -> s.photos.removeAll { it.id == p.id }; Walls.drop(ctx, p.id); if (s.look.wall == p.wall) s.applyLook(s.look.copy(wall = "", kop = if (!l.isGlass && l.kop == 70) 100 else l.kop)) else s.save() }; close() }, Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                        }; Sheet.HISTORY -> History(b, { open(Sheet.CLEAR) }, close); Sheet.CLEAR -> ClearHistory(s) { open(Sheet.HISTORY) }; Sheet.VARS -> Vars(b, close); Sheet.PICK -> PickKey(b, pal, picking, close); Sheet.COLOR -> Colour(accent) { set(s.look.copy(accent = it, auto = false, sys = false), false); close() }; Sheet.SAVE -> SaveLook(s, close); Sheet.LICENSE -> Licenses((b.H * if (shape.low) .5f else .6f).dp); Sheet.ABOUT -> About(s, { open(Sheet.UPDATE) }) { open(Sheet.LICENSE) }; Sheet.UPDATE -> UpdateNotes(s, (b.H * if (shape.low) .28f else .42f).dp, close); Sheet.UNIT -> PickUnit(b, side, (b.H * if (shape.low) .32f else .6f).dp, close); Sheet.DATE -> PickDate(b, close) }
                    } }
                } }
            }
        }
    }
}

private fun screenOf(win: androidx.compose.ui.unit.IntSize, d: Float) = androidx.compose.ui.geometry.Offset(maxOf(1, win.width) / d, maxOf(1, win.height) / d)
/** 换样式前先在后台把背景和玻璃算好，换的那一下才不会卡 */
private class Ready {
    private class Made(val artKey: List<Any?>, val art: Art, val kitKey: List<Any?>, val kit: GlassKit?)
    @Volatile private var made: Made? = null; private var early: Thread? = null
    /** 打开 App 时提前算的那一份还没好，就等它一下 */
    private fun last(): Made? { early?.let { it.join(); early = null }; return made }
    fun art(k: List<Any?>) = last()?.takeIf { it.artKey == k }?.art
    fun kit(k: List<Any?>) = last()?.takeIf { it.kitKey == k }?.kit
    private fun keyOf(id: String, p: Photo?, win: androidx.compose.ui.unit.IntSize, d: Float, dark: Boolean, accent: Int, x: Look) = listOf(listOf(id, p, win, d), dark, accent, x.isGlass, x.wet, Feel(x.clear, x.blur, x.blurLiquid, x.bend))
    private fun cook(id: String, p: Photo?, c: Pic?, win: androidx.compose.ui.unit.IntSize, d: Float, dark: Boolean, accent: Int, x: Look): Made {
        val a = artOf(id, p, c, screenOf(win, d)); val k = if (x.isGlass || x.frost && id.isNotEmpty()) GlassKit.bake(a, dark, Color(accent), if (dark) Color.Black else Color(0xFFF7F7F7), win, d, x) else null
        return Made(listOf(id, p, win, d), a, keyOf(id, p, win, d, dark, accent, x), k)
    }
    suspend fun make(id: String, p: Photo?, c: Pic?, win: androidx.compose.ui.unit.IntSize, d: Float, dark: Boolean, accent: Int, x: Look) {
        if (last()?.kitKey == keyOf(id, p, win, d, dark, accent, x)) return
        made = withContext(Dispatchers.Default) { cook(id, p, c, win, d, dark, accent, x) }
    }
    fun boot(a: android.app.Activity, s: CalcState) {
        val x = s.look; val id = s.wallId(); if (!x.isGlass && !(x.frost && id.isNotEmpty())) return
        val m = a.resources.displayMetrics; val win = if (Build.VERSION.SDK_INT >= 30) a.windowManager.currentWindowMetrics.bounds.let { androidx.compose.ui.unit.IntSize(it.width(), it.height()) } else { val r = android.graphics.Point(); @Suppress("DEPRECATION") a.windowManager.defaultDisplay.getRealSize(r); androidx.compose.ui.unit.IntSize(r.x, r.y) }
        val dark = if (x.theme == "system") a.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES else x.theme == "dark"
        early = kotlin.concurrent.thread(name = "glass") { try { val p = s.photos.find { it.wall == id }; val c = p?.let { Walls.load(a, it.id) }; val t = toneOf(id, c); made = cook(id, p, c, win, m.density, dark, (if (x.sys) sysAccent(a, dark) else null) ?: if (x.auto && t != null) t else x.accent, x) } catch (_: Throwable) {} }
    }
}

/** 系统从手机壁纸取出来的颜色，安卓 12 才有 */
fun sysAccent(c: android.content.Context, dark: Boolean): Int? = if (Build.VERSION.SDK_INT < 31) null else c.getColor(if (dark) android.R.color.system_accent1_300 else android.R.color.system_accent1_600)

/** 底色和壁纸 */
@Composable
private fun Backdrop(art: Art, dark: Boolean, accent: Color, base: Color, source: Modifier) = Spacer(Modifier.fillMaxSize().then(source).clipToBounds().drawBehind { paintWall(art, dark, accent, base) })

private fun loadImage(ctx: android.content.Context, uri: Uri): Bitmap? {
    fun open() = ctx.contentResolver.openInputStream(uri)
    if (Build.VERSION.SDK_INT >= 28) return android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(ctx.contentResolver, uri)) { d, i, _ -> d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE; val k = 1600f / max(i.size.width, i.size.height); if (k < 1) d.setTargetSize((i.size.width * k).toInt().coerceAtLeast(1), (i.size.height * k).toInt().coerceAtLeast(1)) }
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; open()?.use { BitmapFactory.decodeStream(it, null, o) }; var n = 1; while (max(o.outWidth, o.outHeight) / n > 1600) n *= 2
    return open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = n }) }
}

/** 静态的二维算式 */
@Composable
internal fun MathImage(b: Board, c: List<Node>, z: Float, maxW: Float, alpha: Float = 1f) {
    val ink = MiuixTheme.colorScheme.onSurface.toArgb(); val op = MiuixTheme.colorScheme.primary.toArgb(); val name = toText(c)
    val x = remember(c, z, maxW, b.s.look.font, b.s.look.wt) { val r = rowOf(c); val f = lay(r, z, b.pen); if (f.w > maxW) lay(r, max(11f, z * maxW / f.w), b.pen) else f }
    Spacer(Modifier.size((x.w + 4).coerceAtMost(maxW + 4).dp, (x.a + x.d + 4).dp).semantics { contentDescription = name }.drawBehind { val g = drawContext.canvas.nativeCanvas; g.save(); g.scale(density, density); b.pen.draw(g, x, 2f, x.a + 2, ink, op, alpha); g.restore() })
}
@Composable internal fun Note(t: String) = Text(t, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp, textAlign = TextAlign.Center)

@Composable
private fun Vars(b: Board, close: () -> Unit) {
    val s = b.s
    Panel(Modifier.fillMaxWidth()) {
        for (n in listOf("A", "B", "C", "D", "E", "F", "M")) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(n, Modifier.width(30.dp), color = vivid(), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Box(Modifier.weight(1f).heightIn(min = 44.dp).clickable(role = Role.Button) { s.insertVar(n); close() }, contentAlignment = Alignment.CenterStart) { MathImage(b, s.vars[n]?.let { s.short(it) } ?: chars("0"), 20f, minOf(b.W, 640f) - 190) }
            TextButton(tr("存入", "Store"), { if (s.store(n)) s.toast("已存到 $n", "Stored in $n") else s.toast("先算出一个结果再存", "Work out a result first, then store it") }, minHeight = 40.dp, insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp))
        }
    }
    Note(tr("“存入”会保存现在的结果，点数值会把变量填进算式。", "Store keeps the current result. Tap a value to use the variable."))
}

@Composable
private fun PickKey(b: Board, pal: Palette, id: String, close: () -> Unit) {
    val l = b.s.look; val keys = l.keys; val path = remember { Path() }; val round = LocalPage.current != null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in Keys.all.values.filter { it.id !in Keys.core }.chunked(5)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in row) { val used = k.id in keys && k.id != id; val name = if (b.zh) k.zh else k.en
                Spacer(Modifier.weight(1f).height(48.dp).semantics { contentDescription = name }.clickable(role = Role.Button) {
                    val n = keys.toMutableList(); val i = n.indexOf(id); val j = n.indexOf(k.id); if (i >= 0) { if (j >= 0) n[j] = id; n[i] = k.id }; b.s.applyLook(l.withKeys(n)); b.arrange(true); close()
                }.graphicsLayer { alpha = if (used) .5f else 1f }.pane(Pane.KEY, pct = l.r).drawBehind { keyCap(b.pen, l.copy(kop = 100), pal, k.id, b.s.rules.deg, 17f, path, dashed = k.id == id, glassy = l.isGlass, round = round) }) }
            repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    Note(tr("颜色较淡的键已经在键盘上，选它会互换位置。", "Faded keys are already on the keypad. Choosing one swaps the two."))
}

@Composable
private fun Colour(start: Int, done: (Int) -> Unit) {
    var c by remember { mutableStateOf(Color(start)) }
    Panel(Modifier.fillMaxWidth(), inside = PaddingValues(16.dp)) { ColorPicker(c, { c = it }) }
    TextButton(tr("使用这个颜色", "Use this colour"), { done(c.copy(alpha = 1f).toArgb()) }, Modifier.fillMaxWidth().padding(top = 12.dp), colors = ButtonDefaults.textButtonColorsPrimary())
}

@Composable
private fun SaveLook(s: CalcState, close: () -> Unit) {
    var n by remember { mutableStateOf("") }; val auto = tr("我的方案", "My look") + " ${s.presets.size + 1}"
    TextField(n, { n = it.take(16) }, Modifier.fillMaxWidth(), label = tr("方案名称", "Name"), singleLine = true)
    TextButton(tr("保存", "Save"), { s.presets += Preset(n.trim().ifEmpty { auto }, s.look); s.save(); s.toast("已保存", "Saved"); close() }, Modifier.fillMaxWidth().padding(top = 12.dp), colors = ButtonDefaults.textButtonColorsPrimary())
}

@Composable
private fun Licenses(maxH: androidx.compose.ui.unit.Dp) {
    val ctx = androidx.compose.ui.platform.LocalContext.current; val parts = remember { ctx.assets.open("licenses.txt").bufferedReader().use { it.readText() }.split("\n\n") }
    Panel(Modifier.fillMaxWidth()) { LazyColumn(Modifier.heightIn(max = maxH), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(parts) { Text(it.trim(), fontSize = 13.sp) } } }
}

/** 放在主题色上面的字用白色还是黑色 */
fun inkOn(c: Color) = if (1.05f / (c.luminance() + .05f) > 2.6f) Color.White else Color(0xFF1A1A1A)
/** 壁纸配的主题色；没有壁纸、照片没什么颜色，或壁纸本来就跟着主题色时是 null */
fun toneOf(id: String, pic: Pic?): Int? = if (!id.startsWith("p:")) Tone.built[id] else pic?.small?.let { b -> val k = Bitmap.createScaledBitmap(b, 48, 48, true); val px = IntArray(48 * 48); k.getPixels(px, 0, 48, 0, 0, 48, 48); Tone.pick(px) }
