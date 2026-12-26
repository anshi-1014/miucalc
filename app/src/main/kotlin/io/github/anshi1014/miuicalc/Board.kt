package io.github.anshi1014.miuicalc

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class Rect6(val x: Float, val y: Float, val w: Float, val h: Float, val a: Float, val f: Float)

/** 一个按键：目标位置加上会归零的弹簧偏移 */
class Cell(val id: String) {
    var slot = -1; var dead = false; var fresh = true; var held = false
    var base: Rect6? = null
    val x = Spring(0f, 360f); val y = Spring(0f, 360f); val w = Spring(0f, 360f); val h = Spring(0f, 360f); val a = Spring(0f, 360f); val f = Spring(0f, 360f)
    val press = Spring(1f, 1100f); val glow = Spring(0f, 900f); val flip = Spring(1f, 900f); val sink = Spring(0f)
    /** 液态玻璃：手指在按键的哪里，按住以后拖了多远 */
    var tx = 0f; var ty = 0f; val ox = Spring(0f); val oy = Spring(0f)
    var face = id
    /** 这一颗要重画时加一；别的按键不用跟着画 */
    var rev by mutableIntStateOf(0); private set
    fun touch() { rev++ }
    /** 停好了，可以存成贴图（液态玻璃才需要） */
    var rest = false; private set
    fun rest(on: Boolean) { if (rest != on) { rest = on; rev++ } }
    private val all = arrayOf(x, y, w, h, a, f, press, glow, flip, sink, ox, oy); private var was = false
    fun step(dt: Float): Boolean { var m = false; for (s in all) m = s.step(dt) || m; if (m || was) rev++; if (m) rest = false; was = m; return m }
    val px get() = (base?.x ?: 0f) + x.v
    val py get() = (base?.y ?: 0f) + y.v
    val pw get() = max(0f, (base?.w ?: 0f) + w.v)
    val ph get() = max(0f, (base?.h ?: 0f) + h.v)
    val pa get() = ((base?.a ?: 0f) + a.v).coerceIn(0f, 1f)
    val pf get() = max(1f, (base?.f ?: 0f) + f.v)
    val calm get() = !dead && !held && pa > .99f && sink.v == 0f && press.v == 1f && all.all { it.still }
}

private fun lerp(a: Float, b: Float, p: Float) = a + (b - a) * p

/** 彩蛋：掉下来、弹几下、淡出。y 是中心位置 */
class Egg(val x0: Float, private val drop: Boolean) {
    var y = -SIZE; var x = x0 - 26f; var rot = if (drop) -200f else 0f; var a = 1f; private set
    private var v = 0f; private var t = 0f; private var off = false
    fun cancel() { off = true }
    /** 返回还要不要继续 */
    fun step(dt: Float, floor: Float): Boolean {
        t += dt
        if (!drop) { y = floor; x = x0; if (off || t > 1.1f) a = 0f; return a > 0f }
        v += 2300 * dt; y += v * dt
        if (y > floor) { y = floor; v = if (v > 160) -v * .46f else 0f }
        val k = exp(-2.6f * dt); rot *= k; x = x0 + (x - x0) * k
        if (off || t > 2f) a -= dt / if (off) .16f else .35f
        return a > 0f
    }
    companion object { const val SIZE = 68f }
}

/** 键盘、显示区的排版、动画和触控。单位都是 dp。 */
class Board(val s: CalcState, val pen: Pen) {
    /** 显示区要重画时加一 */
    var frame by mutableLongStateOf(0L); private set
    /** 画面在滑动、键盘在展开或移动时加一。只有光标在闪或按键在动时不会加，其他东西就不用跟着画 */
    var flow by mutableLongStateOf(0L); private set
    /** 按键和背景的相对位置在变：左右滑动、键盘往下拉、换经典样式 */
    var drift by mutableLongStateOf(0L); private set
    private var stale = true; private val seen = FloatArray(7) { Float.NaN }
    private fun drifting(): Boolean { var m = false; fun put(i: Int, v: Float) { if (seen[i] != v) { seen[i] = v; m = true } }; put(0, lift); put(1, conv.v); put(2, lcd.v); return m }
    private fun flowing(): Boolean { var m = false; fun put(i: Int, v: Float) { if (seen[i] != v) { seen[i] = v; m = true } }; put(3, page.v); put(4, tool.v); put(5, wall.v); put(6, padTop); return m }
    val wake = Channel<Unit>(Channel.CONFLATED)
    fun kick() { wake.trySend(Unit) }
    var haptic: () -> Unit = {}
    /** iOS 玻璃：按下去是鼓起来，会弹一下。扁平、普通玻璃和 miuix 玻璃共用往里收的那一套 */
    var liquid = false
    /** 两种液态玻璃的折射都比较花时间，按键不动时存成贴图 */
    var cached = false
    var copy: (String) -> Unit = {}
    var pickKey: (String) -> Unit = {}

    val cells = mutableStateListOf<Cell>()
    private val byId = HashMap<String, Cell>()
    val open = Spring(0f, 340f)
    private val topOff = Spring(0f, 360f)
    /** 收起时往下拉，整块的位移 */
    private val pull = Spring(0f, 320f)
    private var span = 1f
    val lift get() = pull.v
    var egg: Egg? = null; private set
    var eggOn by mutableStateOf(false); private set
    val page = Spring(1f, 300f)
    var pageShown by mutableStateOf(false)
    var pageOpen = false; private set
    /** 0 是计算，1 是换算 */
    val conv = Spring(0f, 300f)
    var convOn by mutableStateOf(false); private set
    var convShown by mutableStateOf(false); private set
    var calcShown by mutableStateOf(true); private set
    val tool = Spring(1f, 300f)
    var toolOn by mutableStateOf(false); private set
    /** 现在看到的是哪一层，跟 LocalDeck 一样 */
    val deck get() = if (wallOn) 4 else if (pageShown && pageOpen) 3 else if (toolOn) 2 else if (convOn) 1 else 0
    var toolShown by mutableStateOf(false); private set
    val scene = Scene()
    val exprA = Spring(1f); val resA = Spring(.55f); val lcd = Spring(0f, 300f); val errA = Spring(0f, 600f)
    var errText = ""
    val cx = Spring(0f, 900f); val cy = Spring(0f, 900f); val chh = Spring(40f, 900f); var blink = true; set(v) { if (field != v) { field = v; stale = true } }
    private var carets: List<Caret> = emptyList()

    var W = 0f; var H = 0f; var insTop = 0f; var insBottom = 0f; var insL = 0f; var insR = 0f
    val wide get() = W >= Shape.WIDE; private val low get() = wide && H < Shape.LOW
    /** 顶部一排有多高 */
    val head get() = if (low) 54f else 56f
    /** 显示区的顶端。平板直放的经典样式很高，屏幕那一块只留一截，不会空空一大片 */
    val roof get() = max(insTop + head + bar, if (wide && s.look.isCasio) padTop - 364 else 0f)
    /** 显示区上面的按钮组（撤销、重做、历史记录）占多高。键盘展开时显示区要留给算式，就是 0，按钮回到小横条旁边和右上角 */
    var bar by androidx.compose.runtime.mutableFloatStateOf(0f); private set
    private fun regroup() { val v = if (!wide && (s.look.isCasio || open.t < .5f) && geo(0f).first - insTop - head - BAR >= ROOM) BAR else 0f; if (v != bar) { bar = v; stale = true; display() } }
    /** 撤销和重做放得进顶部一排 */
    val roomy get() = W - insL - insR >= 636f
    private var baseTop = 0f
    var padTop = 0f; private set
    private var rects: List<Rect6> = emptyList()
    private var scroll = 0f; private var panning = false; private var openBefore = 0f

    init { s.vertical = ::vertical; s.egg = { if (it) { egg = Egg(W / 2, Motion.on); eggOn = true; kick() } else { egg?.cancel(); if (eggOn) kick() } } }

    /* ---------- 排布 ---------- */
    private fun geo(p: Float): Pair<Float, List<Rect6>> {
        if (wide) return broad(); val l = s.look; val n = l.gap.toFloat(); val m = 12f; val sz = l.size / 100f; val b = H - insBottom - 10; val avail = H - insTop - insBottom; val cas = l.isCasio
        val hs: FloatArray; val gs: FloatArray
        fun lim(v: Float, lo: Float, hi: Float) = max(lo, min(hi, v))
        if (cas) {
            val g = 13 + min(n, 5f); val tot = lim(avail * .7f * sz, min(300f, avail * .7f), avail - 190); val u = (tot - 8 * g) / (4 * .66f + 4)
            hs = FloatArray(8) { if (it < 4) u * .66f else u }; gs = FloatArray(8) { g }
        } else {
            val c = lim(avail * .565f * sz, min(270f, avail * .6f), avail - 180); val e = lim(avail * .715f * sz, min(320f, avail * .72f), avail - 150)
            val q = lim(avail * .058f, 34f, 50f); val bc = (c - q - 5 * n) / 5; val be = (e - 9 * n) / (5 * .7f + 5)
            hs = FloatArray(10) { i -> max(0f, lerp(if (i < 4) 0f else if (i == 4) q else bc, if (i < 5) be * .7f else be, p)) }
            gs = FloatArray(10) { i -> if (i < 1) 0f else if (i < 5) n * max(0f, p) else n }
        }
        var y = b - hs.sum() - gs.sum(); val top = y - if (cas) 2 else 26; val out = ArrayList<Rect6>()
        for (r in hs.indices) {
            y += gs[r]; val h = hs[r]; val slim = r < if (cas) 4 else 5; val cols = if (cas) (if (slim) 6 else 5) else if (slim) 5 else 4; val w = (W - 2 * m - (cols - 1) * n) / cols
            val a = if (!cas && r < 4) (p * 1.7f - (3 - r) * .16f).coerceIn(0f, 1f) else 1f
            val f = if (slim) min(h * .43f, w * .3f).coerceIn(9f, 20f) else min(h * .46f, w * .4f).coerceIn(14f, 34f)
            for (i in 0 until cols) out += Rect6(m + i * (w + n), y, w, h, a, f)
            y += h
        }
        return top to out
    }
    /** 宽屏：函数键在左边，数字在右边，一样高，全部看得到。经典样式也一样，只是六列对五列 */
    private fun broad(): Pair<Float, List<Rect6>> {
        val l = s.look; val n = l.gap.toFloat(); val cas = l.isCasio; val sz = l.size / 100f; val avail = H - insTop - insBottom; val m = if (low) 12f else 20f; val left = insL + m; val b = H - insBottom - if (low) 8 else 16
        val rows = if (cas) 4 else 5; val a = if (cas) 6 else 5; val z = if (cas) 5 else 4; val g = if (cas) 13 + min(n, 5f) else if (low) min(n, 7f) else n
        val tot = if (low) { val room = avail - head - 8; min((room - (avail * .24f).coerceIn(72f, 96f)) * sz, room - 60) } else min(min(avail * .54f, rows * (if (cas) 118f else 88f) + (rows - 1) * g) * sz, avail - head - 150)
        val h = (tot - (if (cas) rows else rows - 1) * g) / rows; val mid = n * 2.2f; val w = (W - insL - insR - 2 * m - (a + z - 2) * n - mid) / (a + z); val top = b - tot; val out = ArrayList<Rect6>()
        for (part in 0..1) for (r in 0 until rows) for (i in 0 until if (part == 0) a else z) {
            val f = if (part == 0) min(h * .43f, w * .3f).coerceIn(9f, 22f) else min(h * if (low) .52f else .46f, w * .4f).coerceIn(14f, 34f)
            out += Rect6(left + if (part == 0) i * (w + n) else a * w + (a - 1) * n + mid + i * (w + n), top + (if (cas) g else 0f) + r * (h + g), w, h, 1f, f)
        }
        return top - (if (cas) 2 else if (roomy) 4 else 26) to out
    }
    private fun rebase() { val g = geo(open.v); baseTop = g.first; rects = g.second; for (c in cells) rects.getOrNull(c.slot)?.let { if (!c.dead && c.base != it) { c.base = it; c.rest(false); c.touch() } } }

    fun face(id: String) = if (s.shift && !s.look.isCasio) Keys.all[id]?.shift ?: id else id
    fun refaces() { for (c in cells) { val f = face(c.id); if (f != c.face) { c.face = f; if (Motion.on) c.flip.snap(0f).to(1f); c.touch() } }; kick() }

    /** flip：旧位置变成偏移，再弹回新位置 */
    fun arrange(flip: Boolean) {
        if (W <= 0) return
        val list = s.look.keys; val live = list.toSet()
        for (id in list) if (id !in byId) Cell(id).also { byId[id] = it; cells += it }
        for (c in cells) { c.dead = c.id !in live; c.slot = list.indexOf(c.id) }
        regroup(); span = max(1f, geo(0f).first - geo(1f).first); val g = geo(open.v); val oldTop = baseTop + topOff.v; baseTop = g.first; rects = g.second
        for (c in cells) {
            val o = c.base; val r = if (c.dead) null else rects[c.slot]
            if (r == null) { if (o != null && o.a != 0f) { c.a.v += o.a; c.base = Rect6(o.x, o.y, o.w, o.h, 0f, o.f) }; if (!flip) c.a.snap(0f); continue }
            if (c.fresh) { c.fresh = false; if (flip) { c.a.v = -1f; c.y.v = 30f } }
            else if (flip && o != null) { c.x.v += o.x - r.x; c.y.v += o.y - r.y; c.w.v += o.w - r.w; c.h.v += o.h - r.h; c.a.v += o.a - r.a; c.f.v += o.f - r.f }
            c.base = r
        }
        for (c in cells) { c.rest(false); c.touch() }; stale = true
        if (flip) topOff.v = oldTop - baseTop else topOff.snap(0f)
        padTop = baseTop + topOff.v + lift; lcd.to(if (s.look.isCasio) 1f else 0f); if (!flip) lcd.snap(lcd.t)
        display(); kick()
    }
    fun resize(w: Float, h: Float, t: Float, b: Float, l: Float = 0f, r: Float = 0f) { if (w == W && h == H && t == insTop && b == insBottom && l == insL && r == insR) return; insL = l; insR = r; W = w; H = h; insTop = t; insBottom = b; arrange(false) }
    fun setOpen(o: Boolean) { open.to(if (o) 1f else 0f); s.open = o; s.save(); regroup(); kick() }
    fun edit(on: Boolean) { s.editing = on; if (on) { showConv(false); s.conv.editing = false }; if (on) { s.shift = false; refaces(); openBefore = open.t; open.to(1f) } else open.to(openBefore); regroup(); for (c in cells) c.rest(false); stale = true; kick() }
    fun showPage(on: Boolean) { pageOpen = on; if (on) pageShown = true; page.to(if (on) 0f else 1f); kick() }

    fun showConv(on: Boolean, v: Float = 0f) { convDrag = false; convOn = on; convNear = on; if (on) convShown = true else calcShown = true; conv.to(if (on) 1f else 0f); if (Motion.on && v != 0f) conv.d = v.coerceIn(-6f, 6f); kick() }
    /** 拖顶部的滑块，两个画面跟着手指走 */
    private var convDrag = false
    /** 滑块离哪一边近，文字就强调哪一边 */
    var convNear by mutableStateOf(false); private set
    fun dragConv(x: Float) { convNear = x > .5f; convDrag = true; convShown = true; calcShown = true; conv.snap(x); kick() }
    /** 壁纸页 */
    val wall = Spring(1f, 300f)
    var wallOn by mutableStateOf(false); private set
    var wallShown by mutableStateOf(false); private set
    fun showWall(on: Boolean) { wallOn = on; if (on) wallShown = true; wall.to(if (on) 0f else 1f); kick() }
    fun undo() { haptic(); s.undo(); refaces() }
    fun redo() { haptic(); s.redo(); refaces() }
    /** 长按用的比较重的一下振动 */
    var thud: () -> Unit = {}
    fun showTool(on: Boolean) { toolOn = on; if (on) toolShown = true; tool.to(if (on) 0f else 1f); kick() }

    /* ---------- 每一帧 ---------- */
    private val pages by lazy { arrayOf(page, conv, tool, wall, lcd) }; private val signs by lazy { arrayOf(exprA, resA, errA, cx, cy, chh) }
    fun tick(dt: Float): Boolean {
        var on = open.step(dt); if (on) rebase()
        on = topOff.step(dt) || on; on = pull.step(dt) || on
        val pt = baseTop + topOff.v + lift; if (abs(pt - padTop) > .01f) { padTop = pt; display() }
        val gone = ArrayList<Cell>()
        for (c in cells) { val m = c.step(dt); on = on || m; if (c.dead && !m && c.pa < .01f) gone += c }
        if (gone.isNotEmpty()) { cells.removeAll(gone); gone.forEach { byId.remove(it.id) } }
        for (x in pages) on = x.step(dt) || on
        for (x in signs) if (x.step(dt)) { on = true; stale = true }
        if (scene.step(dt)) { on = true; stale = true }
        if (page.still && !pageOpen && pageShown) pageShown = false
        egg?.let { stale = true; if (it.step(dt * Motion.speed, padTop - Egg.SIZE / 2)) on = true else { egg = null; eggOn = false } }
        if (conv.still && !convDrag) { convShown = convOn; calcShown = !convOn }
        if (tool.still && !toolOn && toolShown) toolShown = false
        if (wall.still && !wallOn && wallShown) wallShown = false
        // 位置变了，玻璃里的背景就要重算；停下来以后，一帧存几颗，不要挤在同一帧
        val drifts = drifting(); if (flowing() || drifts) flow++
        if (drifts) { drift++; stale = true; for (c in cells) c.rest(false) }
        else if (cached && !s.editing && deck == 0) { var n = 6; for (c in cells) if (!c.rest && c.calm && n-- > 0) c.rest(true); if (cells.any { !it.rest && it.calm }) on = true }
        if (stale) { stale = false; frame++ }
        return on
    }

    /* ---------- 显示区排版 ---------- */
    private val eq = Node(T.VAR, "=")
    private fun mark(c: List<Node>) { c.forEachIndexed { i, n -> n.ix = i; n.s.forEach { mark(it.c) } } }
    private fun cur() = carets.find { it.row === s.ed.row && it.i == s.ed.i }

    fun display() {
        if (W <= 0) return
        val cas = s.look.isCasio; val px = if (cas) 28f else 24f; val lx = insL + px; val rx0 = W - insR - px; val w = rx0 - lx; val av = max(if (low) 44f else 60f, padTop - roof - (if (cas) 22 else 12) - if (s.look.vy == "split") 10 else 0); val fs = s.look.fs / 100f * if (low) 1.05f else if (wide) 1.5f else (W / 390).coerceIn(.85f, 1.35f)
        val bot = if (cas) -20f else -14f; val list = ArrayList<Item>(); var rh = if (s.err != null) 34f else 0f; var res: Box? = null
        fun at(a: String, bw: Float) = when (a) { "l" -> lx; "c" -> (lx + rx0 - bw) / 2; else -> rx0 - bw }
        s.form?.let { f ->
            val row = rowOf(listOf(eq) + f.c); mark(row.c); val key = { n: Node, p: String -> "r$p/${n.ix}" }
            var z = (if (s.done) 54 else 27) * fs; var r = lay(row, z, pen, key = key); val q = minOf(1f, w / r.w, av * (if (!s.done) .36f else if (low) .5f else .56f) / (r.a + r.d))
            if (q < 1) { z = max(12f, z * q); r = lay(row, z, pen, key = key) }
            res = r; rh = r.a + r.d + if (low) 5f else (if (s.done) 14 else 10) * fs
        }
        var ez = (if (s.done) 25 else 46) * fs; var e = lay(s.ed.root, ez, pen); val eh = max(if (low) 14f else 24f, av - rh)
        repeat(4) { val q = minOf(1f, max(w / max(1f, e.w), if (s.done) .5f else .62f * 46 * fs / ez), eh / (e.a + e.d)); if (q <= .985f && ez > 13f) { ez = max(13f, ez * q); e = lay(s.ed.root, ez, pen) } }
        carets = e.carets; val over = max(0f, e.w - w); var x0 = if (over > 0) rx0 - e.w else at(s.look.ex, e.w)
        if (over > 0) { val c = cur(); if (c != null && !panning && !s.done) { val at = x0 + scroll + c.x; if (at < lx + 16) scroll += lx + 16 - at; if (at > rx0) scroll -= at - rx0 }; scroll = scroll.coerceIn(0f, over); x0 += scroll } else scroll = 0f
        val sh = if (s.look.vy == "mid") -max(0f, av - rh - e.a - e.d) / 2 else 0f
        res?.let { r -> val rx = at(s.look.rx, r.w); val ry = bot + sh - r.d - anchor(1); for (t in r.items) { t.x += rx; t.y += ry; t.g = 1; list += t } }; errY = bot + sh - 6 - anchor(1)
        val y0 = (if (s.look.vy == "split") bot - av + e.a else bot + sh - rh - e.d) - anchor(0); for (t in e.items) { t.x += x0; t.y += y0; list += t }; for (c in carets) { c.x += x0; c.y += y0 }
        if (s.fly != 0f) { scene.fly = s.fly; s.fly = 0f }
        scene.target(list, pen); exprA.to(if (s.done) .55f else 1f); resA.to(if (s.done) 1f else .55f)
        s.err?.let { errText = if (zh) it.zh else it.en }; errA.to(if (s.err != null) 1f else 0f)
        cur()?.let { cx.to(it.x); cy.to(it.y - it.z * .72f); chh.to(it.z * .84f); blink = true }
        stale = true; kick()
    }
    var zh = true
    var errY = 0f; private set
    /** 算式(0)和结果(1)贴着哪里：键盘上沿是 0，显示区顶端是负数。这样键盘展开时字不会晃 */
    fun anchor(g: Int): Float { val r = padTop - roof; return when (s.look.vy) { "mid" -> -r / 2; "split" -> if (g == 0) -r else 0f; else -> 0f } }

    private fun vertical(d: Int) {
        val c = cur() ?: return; fun mid(q: Caret) = q.y - q.z * .3f
        carets.filter { it !== c && (mid(it) - mid(c)) * d >= min(c.z, it.z) * .22f }.minByOrNull { (mid(it) - mid(c)) * d + abs(it.x - c.x) * .8f }?.let { s.ed.row = it.row; s.ed.i = it.i }
    }

    /* ---------- 触控 ---------- */
    interface Touch { fun move(x: Float, y: Float, t: Long) {}; fun up(cancel: Boolean) }
    private var swipe: Touch? = null
    fun press(id: String) { s.press(id); refaces() }

    fun down(x: Float, y: Float, now: Long, scope: CoroutineScope): Touch? {
        val c = cells.filter { !it.dead && it.pa > .5f }.find { val r = it.base!!; x >= r.x - 3 && x <= r.x + r.w + 3 && y >= r.y - 3 && y <= r.y + r.h + 3 }
        if (s.editing) return c?.let { DragKey(it, x, y) }
        if (c != null) return KeyTouch(c, x, y, now, scope)
        if (y >= padTop && !s.look.isCasio && !wide) return KeyTouch(null, x, y, now, scope)
        return if (y < padTop) ShowTouch(x, y, scope) else null
    }

    /** 点键、长按删除，或者变成上滑展开 */
    private inner class KeyTouch(val c: Cell?, val x0: Float, val y0: Float, var lt: Long, scope: CoroutineScope) : Touch {
        var live = true; var did = false; var ly = 0f; var vel = 0f; var job: Job? = null; val drag = PadDrag()
        init {
            if (c != null) { if (liquid) { c.tx = x0 - c.px; c.ty = y0 - c.py - lift; c.sink.to(if (Motion.on) 1f else 0f, 300f, .5f) } else c.sink.to(if (Motion.on) 1f else 0f, Press.DOWN, Press.DAMP); c.glow.to(1f); haptic(); kick(); if (c.id == "del") job = scope.launch { delay(420); while (true) { did = true; press("del"); delay(70) } } }
        }
        private fun release() { live = false; job?.cancel(); if (liquid) { c?.sink?.to(0f, 300f, .5f); c?.ox?.to(0f, 300f, .5f); c?.oy?.to(0f, 300f, .5f) } else c?.sink?.to(0f, Press.UP, Press.DAMP); c?.glow?.to(0f); kick() }
        override fun move(x: Float, y: Float, t: Long) {
            val dx = x - x0; val dy = y - y0
            if (swipe === this) {
                val dt = max(1L, t - lt); vel = lerp(vel, (y - ly) / dt * 1000, .5f); lt = t; ly = y
                drag.move(y); open.snap(drag.p); pull.snap(drag.lift); rebase(); kick()
            } else if (live && swipe == null && !s.look.isCasio && !wide && abs(dy) > 16 && abs(dy) > abs(dx) * 1.2f) { swipe = this; drag.begin(open.v, lift, y, span); ly = y; vel = 0f; lt = t; release() }
            else if (live && (abs(dx) > 60 || wide && abs(dy) > 60)) release()
            else if (live && liquid && c != null && Motion.on) { c.rest(false); c.touch(); c.ox.snap(dx); c.oy.snap(dy); c.tx = x - c.px; c.ty = y - c.py - lift; kick() }
        }
        override fun up(cancel: Boolean) {
            val was = live; release()
            if (swipe === this) { swipe = null; if (SystemClock.uptimeMillis() - lt > 90) vel = 0f; setOpen(drag.opens(vel)); pull.to(0f); if (Motion.on) open.d = drag.speed(vel); kick(); return }
            if (was && !cancel) { if (c == null) setOpen(open.t < .5f) else if (!did) press(face(c.id)) }
        }
    }

    /** 编辑按键位置：拖动互换，点按更换 */
    private inner class DragKey(val c: Cell, val x0: Float, val y0: Float) : Touch {
        val b0 = c.base!!; val list0 = s.look.keys; val i0 = c.slot; val ox = c.x.v; val oy = c.y.v; var moved = false
        init { c.press.to(1.08f); c.held = true; haptic(); kick() }
        override fun move(x: Float, y: Float, t: Long) {
            val dx = x - x0; val dy = y - y0; if (!moved && hypot(dx, dy) < 8) return; moved = true
            val mx = b0.x + ox + dx + b0.w / 2; val my = b0.y + oy + dy + b0.h / 2
            val j = rects.indexOfFirst { mx > it.x && mx < it.x + it.w && my > it.y && my < it.y + it.h }
            if (j >= 0 && j != c.slot) { s.look = s.look.withKeys(list0.toMutableList().also { it[i0] = list0[j]; it[j] = list0[i0] }); arrange(true); haptic() }
            val b = c.base!!; c.x.snap(mx - b.x - b.w / 2); c.y.snap(my - b.y - b.h / 2); c.touch(); kick()
        }
        override fun up(cancel: Boolean) { c.held = false; c.press.to(1f); c.x.to(0f); c.y.to(0f); s.save(); kick(); if (!moved && !cancel) pickKey(c.id) }
    }

    /** 显示区：点一下放光标，左右拖看长算式，长按复制结果 */
    private inner class ShowTouch(val x0: Float, val y0: Float, scope: CoroutineScope) : Touch {
        val sc = scroll; var moved = false; var held = false
        val job = scope.launch { delay(520); s.form?.let { held = true; copy(toText(it.c)); haptic() } }
        override fun move(x: Float, y: Float, t: Long) { if (!moved && abs(x - x0) > 8) { moved = true; job.cancel() }; if (moved) { panning = true; scroll = sc + x - x0; display() } }
        override fun up(cancel: Boolean) {
            job.cancel(); panning = false; if (moved || held || cancel) return
            if (s.done) { s.resume(); display() }
            carets.minByOrNull { hypot(it.x - x0, (it.y - it.z * .3f - (y0 - padTop - anchor(0))) * 1.3f) }?.let { s.caretAt(it.row, it.i) }
        }
    }
}

/** 按钮组这一排的高度，和放了以后显示区至少要剩多少 */
private const val BAR = 42f; private const val ROOM = 94f
