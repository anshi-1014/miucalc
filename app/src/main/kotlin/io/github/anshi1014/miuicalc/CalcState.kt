package io.github.anshi1014.miuicalc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 算式、结果和设置。界面只读这里，按键只改这里。 */
class CalcState {
    var look by mutableStateOf(Look())
    var rules by mutableStateOf(Rules())
    var lang by mutableStateOf("system")
    var open by mutableStateOf(false)
    var shift by mutableStateOf(false)
    var editing by mutableStateOf(false)
    val past = mutableStateListOf<Past>()
    val presets = mutableStateListOf<Preset>()
    val photos = mutableStateListOf<Photo>()
    val vars = mutableStateMapOf<String, V>()
    var ans: V? = null
    val ed = Editor()
    val conv = ConvState(this)
    /* 检查更新 */
    var auto by mutableStateOf(true)
    var checked = 0L
    var skip = ""
    var found by mutableStateOf<Release?>(null)

    /** 每次显示内容变了就加一，显示区据此重排 */
    var rev by mutableIntStateOf(0); private set
    var done = false; private set
    var result: V? = null; private set
    var forms: List<Engine.Form> = emptyList(); private set
    var form: Engine.Form? = null; private set
    var err: Err? = null; private set
    var fly = 0f
    /** 上下移动要看排版位置，由显示区提供 */
    var vertical: (Int) -> Unit = {}
    var toast: (String, String) -> Unit = { _, _ -> }
    var save: () -> Unit = {}
    private var kept: String? = null
    var egg: (Boolean) -> Unit = {}
    /** 桌面图标是哪一款，空的是原本的；egged 是触发过 1014 彩蛋，隐藏的那一款才会出现 */
    var icon by mutableStateOf(""); var egged by mutableStateOf(false)
    private var taps = 0

    /* 撤销：算式每变一次记一步 */
    private class Step(val m: Mem, val row: Row, val i: Int)
    private val steps = ArrayDeque<Step>()
    /** 撤销掉的，重做时拿回来；一有新的输入就清空 */
    private val ahead = ArrayDeque<Step>()
    var canUndo by mutableStateOf(false); private set
    var canRedo by mutableStateOf(false); private set
    private inline fun track(f: () -> Unit) {
        val b = Step(memOf(ed.root), ed.row, ed.i); f()
        if (b.m.same(ed.root) || (ed.empty && b.m.empty)) return
        steps.addLast(b); if (steps.size > 80) steps.removeFirst(); ahead.clear(); marks()
    }
    private fun marks() { canUndo = steps.isNotEmpty(); canRedo = ahead.isNotEmpty() }
    fun undo() = step(steps, ahead)
    fun redo() = step(ahead, steps)
    private fun step(from: ArrayDeque<Step>, to: ArrayDeque<Step>) {
        val b = from.removeLastOrNull() ?: return; to.addLast(Step(memOf(ed.root), ed.row, ed.i)); marks()
        taps = 0; egg(false); done = false; kept = null; err = null; ed.restore(b.m, b.row, b.i); update()
    }

    private fun ctx() = Engine.Ctx(rules.deg, ans, vars, rules.pct)
    private fun changed() { rev++; save() }
    fun applyLook(l: Look) { look = l; save() }

    private fun begin(keep: Boolean = false) { if (!done) return; done = false; kept = null; fly = 70f; ed.reset(); if (keep) ed.ins(Node(T.VAR, "Ans")) }
    private fun put(s: String, keep: Boolean = false) { begin(keep); ed.type(s) }

    fun press(id0: String) = track { act(id0) }
    private fun act(id0: String) {
        if (id0 == "eq" && toText(ed.root.c) == "1014") { if (++taps == 10) { taps = 0; egg(true); if (!egged) { egged = true; save(); toast("解锁了隐藏图标，在“设置 → 图标”", "Hidden icon unlocked. See Settings → App icon") } } } else { taps = 0; egg(false) }
        var id = id0; val was = shift
        if (id != "shift" && shift) { shift = false; if (look.isCasio) Keys.all[id]?.shift?.let { id = it } }
        err = null
        when (id) {
            in Keys.core.filter { it.length == 1 } -> put(id)
            "dot" -> put("."); "pi" -> put("π"); "e" -> put("e"); "lp" -> put("("); "rp" -> put(")")
            "add" -> put("+", true); "sub" -> put("−", true); "mul" -> put("×", true); "div" -> put("÷", true); "pct" -> put("%", true); "fact" -> put("!", true); "ncr" -> put("C", true); "npr" -> put("P", true)
            "sin", "cos", "tan", "asin", "acos", "atan", "ln", "log" -> { begin(); ed.ins(Node(T.FN, id)) }
            "frac" -> { begin(); ed.struct(T.FRAC) }; "mixed" -> { begin(); ed.struct(T.MIXED) }; "sqrt" -> { begin(); ed.struct(T.SQRT) }; "root" -> { begin(); ed.struct(T.ROOT) }; "abs" -> { begin(); ed.struct(T.ABS) }; "logb" -> { begin(); ed.struct(T.LOGB) }
            "cbrt" -> { begin(); ed.struct(T.ROOT); ed.type("3"); ed.right() }
            "exp" -> { begin(true); ed.into(ed.ins(Node(T.SCI)), 0) }
            "pow" -> { begin(true); ed.power() }; "sq" -> { begin(true); ed.power("2") }; "cube" -> { begin(true); ed.power("3") }; "inv" -> { begin(true); ed.power("−1") }
            "expe" -> { begin(); ed.type("e"); ed.power() }; "exp10" -> { begin(); ed.type("10"); ed.power() }
            "ans" -> insVar("Ans"); "mr" -> insVar("M")
            "left" -> if (done) edit(ed.root.c.size) else ed.left()
            "right" -> if (done) edit(0) else ed.right()
            "up" -> if (!done) vertical(-1); "down" -> if (!done) vertical(1)
            "del" -> if (done) done = false else ed.back()
            "ac" -> { done = false; kept = null; fly = 50f; ed.reset() }
            "shift" -> { shift = !was; return }
            "deg" -> { rules = rules.copy(deg = !rules.deg); done = false }
            "sd" -> { cycle(null); return }; "mixsd" -> { cycle("mixed"); return }
            "mplus", "mminus" -> { val v = value(); if (v != null) try { val m = vars["M"] ?: V.of(0); val n = if (id == "mplus") Engine.add(m, v) else Engine.sub(m, v); vars["M"] = n; val s = "M = " + toText(short(n)); toast(s, s) } catch (e: CalcError) { err = e.e }; changed(); return }
            "eq" -> { equals(); return }
        }
        update()
    }
    private fun edit(i: Int) { done = false; ed.row = ed.root; ed.i = i }
    fun insVar(n: String) { begin(); ed.ins(Node(T.VAR, n)) }
    fun caretAt(r: Row, i: Int) { done = false; ed.row = r; ed.i = i; err = null; update() }
    fun resume() { done = false }

    fun value(): V? = try { if (done) result else Engine.evaluate(ed.root, ctx()) } catch (e: CalcError) { err = e.e; null }
    fun short(v: V) = Engine.forms(v, rules.fix, rules.sep)[0].c

    private fun hasDot(r: Row): Boolean = r.c.any { it.isCh(".") || it.s.any(::hasDot) }
    private fun show(v: V) {
        result = v; forms = Engine.forms(v, rules.fix, rules.sep)
        form = forms.find { it.kind == kept } ?: if (rules.first == "dec" || (rules.first == "auto" && hasDot(ed.root))) forms.last() else forms.first()
    }
    private fun equals() {
        if (done || ed.empty) return
        try { val v = Engine.evaluate(ed.root, ctx()); show(v); done = true; ans = v; val h = Past(ed.root.c.map { it.copy() }, form!!.c); now = h.id; past.add(0, h); while (past.size > 100) past.removeAt(past.indexOfLast { !it.pin }.takeIf { it > 0 } ?: break) }
        catch (e: CalcError) { err = e.e; forms = emptyList(); form = null }
        changed()
    }
    private fun cycle(kind: String?) {
        if (forms.isEmpty()) return
        if (forms.size < 2) return toast("这个结果只有一种写法", "This result has only one form")
        val f = if (kind != null) forms.find { it.kind == kind } ?: form!! else forms[(forms.indexOf(form) + 1) % forms.size]
        form = f; kept = f.kind; if (done) swap(now) { Past(it.c, f.c, it.pin, it.id) }; changed()
    }
    fun update() {
        forms = emptyList(); form = null
        if (!ed.empty && !ed.root.c.all { it.isCh("0123456789.") }) try { show(Engine.evaluate(ed.root, ctx())) } catch (_: CalcError) {}
        changed()
    }
    /* 历史记录。past 按时间排，置顶的只是显示在前面 */
    private var now = 0L
    private var before: List<Past>? = null
    /** 刚删掉几条，还可以撤销；0 就是没有 */
    var gone by mutableIntStateOf(0); private set
    val shownPast get() = past.filter { it.pin } + past.filter { !it.pin }
    private fun swap(id: Long, f: (Past) -> Past) { val i = past.indexOfFirst { it.id == id }; if (i >= 0) past[i] = f(past[i]) }
    private fun cut(f: (Past) -> Boolean) { val old = past.toList(); if (!past.removeAll(f)) return; if (before == null) before = old; gone = before!!.size - past.size; save() }
    fun remove(id: Long) = cut { it.id == id }
    /** 置顶的留着 */
    fun clearPast() = cut { !it.pin }
    fun pin(id: Long) { forget(); swap(id) { Past(it.c, it.r, !it.pin, it.id) }; save() }
    fun restore() { val b = before ?: return; past.clear(); past.addAll(b); forget(); save() }
    fun forget() { before = null; gone = 0 }

    fun applyRules(r: Rules) { rules = r; kept = null; if (done) { show(result!!); changed() } else update() }
    fun load(c: List<Node>) = track { done = false; kept = null; err = null; ed.reset(c); update() }
    fun insert(c: List<Node>) = track { begin(); err = null; ed.nodes(c); update() }
    fun insertVar(n: String) = track { err = null; insVar(n); update() }
    fun store(n: String): Boolean { if (ed.empty) return false; val v = value() ?: return false; vars[n] = v; save(); return true }
}
