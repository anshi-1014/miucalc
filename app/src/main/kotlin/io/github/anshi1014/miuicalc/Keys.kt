package io.github.anshi1014.miuicalc

enum class Kind { NUM, FN, OP, AC, EQ }
/** 键帽：画成算式、折线图标，或者跟着状态变的文字 */
class Key(val id: String, val kind: Kind, val face: List<Node>, val shift: String? = null, val zh: String, val en: String, val scale: Float = 1f, val icon: List<FloatArray>? = null, val legend: String? = null)

object Keys {
    val all = LinkedHashMap<String, Key>()
    /** 只在换算页出现的键，不进“更换按键”的列表 */
    val conv = HashMap<String, Key>()
    fun get(id: String) = all[id] ?: conv[id]!!
    private val arrow = mapOf("up" to floatArrayOf(6f, 15f, 12f, 9f, 18f, 15f), "down" to floatArrayOf(6f, 9f, 12f, 15f, 18f, 9f), "left" to floatArrayOf(15f, 6f, 9f, 12f, 15f, 18f), "right" to floatArrayOf(9f, 6f, 15f, 12f, 9f, 18f))
    private fun fr(a: String = "x", b: String = "y") = Node(T.FRAC, "", listOf(listOf(ch(a)), listOf(ch(b))))
    private fun up(s: String) = Node(T.POW, "", listOf(listOf(ch(s))))
    private fun rt(i: String? = null) = if (i == null) Node(T.SQRT, "", listOf(listOf(ch("x")))) else Node(T.ROOT, "", listOf(listOf(ch(i)), listOf(ch("x"))))
    private fun k(id: String, kind: Kind, face: List<Node>, zh: String, en: String, shift: String? = null, scale: Float = 1f, legend: String? = null, icon: List<FloatArray>? = null) { all[id] = Key(id, kind, face, shift, zh, en, scale, icon, legend) }

    init {
        val F = Kind.FN
        k("shift", F, listOf(ch("SHIFT")), "第二功能", "Second function"); k("deg", F, listOf(ch("DEG")), "角度或弧度", "Degrees or radians"); k("ans", F, listOf(ch("Ans")), "上次结果", "Last answer", "e")
        for ((id, zh, en) in listOf(Triple("up", "光标上移", "Move up"), Triple("down", "光标下移", "Move down"), Triple("left", "光标左移", "Move left"), Triple("right", "光标右移", "Move right"))) k(id, F, emptyList(), zh, en, icon = listOf(arrow[id]!!))
        for (f in listOf("sin", "cos", "tan")) { k(f, F, listOf(ch(f)), f, f, "a$f"); k("a$f", F, listOf(ch(f), up("−1")), "反 $f", "inverse $f", legend = "$f⁻¹") }
        k("ln", F, listOf(ch("ln")), "ln", "ln", "expe"); k("log", F, listOf(ch("log")), "log", "log", "exp10")
        k("expe", F, listOf(ch("e"), up("x")), "e 的次方", "e to the power", legend = "eˣ"); k("exp10", F, listOf(ch("10"), up("x")), "10 的次方", "10 to the power", legend = "10ˣ")
        k("pow", F, listOf(ch("x"), up("y")), "任意次方", "Power"); k("root", F, listOf(rt("n")), "n 次方根", "nth root"); k("inv", F, listOf(ch("x"), up("−1")), "倒数", "Reciprocal"); k("fact", F, chars("x!"), "阶乘", "Factorial")
        k("abs", F, listOf(Node(T.ABS, "", listOf(listOf(ch("x"))))), "绝对值", "Absolute value", "logb"); k("logb", F, listOf(ch("logₐb")), "任意底对数", "Log with any base", legend = "logₐb")
        k("lp", F, listOf(ch("(")), "左括号", "Open bracket"); k("rp", F, listOf(ch(")")), "右括号", "Close bracket"); k("pi", F, listOf(ch("π")), "π", "pi"); k("e", F, listOf(ch("e")), "e", "e")
        k("exp", F, listOf(ch("×10"), up("x")), "科学记数", "Times ten to the power", "pi")
        k("frac", F, listOf(fr()), "分数", "Fraction", "mixed", 1.12f); k("mixed", F, listOf(ch("a"), fr()), "带分数", "Mixed fraction", scale = 1.05f, legend = "a b/c")
        k("sq", F, listOf(ch("x"), up("2")), "平方", "Square", "cube"); k("cube", F, listOf(ch("x"), up("3")), "立方", "Cube", legend = "x³"); k("sqrt", F, listOf(rt()), "平方根", "Square root", "cbrt"); k("cbrt", F, listOf(rt("3")), "立方根", "Cube root", legend = "³√")
        k("ac", Kind.AC, listOf(ch("AC")), "全部清除", "Clear all"); k("del", Kind.AC, emptyList(), "删除", "Delete", icon = listOf(floatArrayOf(9f, 5.5f, 20.5f, 5.5f, 20.5f, 18.5f, 9f, 18.5f, 3.5f, 12f, 9f, 5.5f), floatArrayOf(12f, 9.6f, 17f, 14.4f), floatArrayOf(17f, 9.6f, 12f, 14.4f)))
        k("pct", Kind.OP, listOf(ch("%")), "百分号", "Percent"); k("div", Kind.OP, listOf(ch("÷")), "除", "Divide", "ncr"); k("mul", Kind.OP, listOf(ch("×")), "乘", "Multiply", "npr"); k("sub", Kind.OP, listOf(ch("−")), "减", "Minus", "mminus"); k("add", Kind.OP, listOf(ch("+")), "加", "Plus", "mplus"); k("eq", Kind.EQ, listOf(ch("=")), "等于", "Equals")
        k("ncr", F, chars("nCr"), "组合", "Combinations", legend = "nCr"); k("npr", F, chars("nPr"), "排列", "Permutations", legend = "nPr"); k("mplus", F, chars("M+"), "加到 M", "Add to M", "mminus", legend = "M+"); k("mminus", F, chars("M−"), "从 M 减去", "Subtract from M", legend = "M−"); k("mr", F, listOf(ch("M")), "取出 M", "Recall M")
        k("sd", Kind.NUM, listOf(fr(), ch("⇄"), ch("0.5")), "分数和小数互换", "Switch fraction and decimal", "mixsd", .7f); k("mixsd", Kind.NUM, listOf(ch("="), ch("a"), fr()), "显示带分数", "Show as mixed fraction", scale = .8f, legend = "a b/c")
        k("dot", Kind.NUM, listOf(ch(".")), "小数点", "Decimal point"); for (d in 0..9) k("$d", Kind.NUM, listOf(ch("$d")), "$d", "$d")
        fun c(id: String, kind: Kind, face: List<Node>, zh: String, en: String, icon: List<FloatArray>? = null) { conv[id] = Key(id, kind, face, null, zh, en, 1f, icon) }
        c("00", Kind.NUM, listOf(ch("00")), "00", "00"); c("neg", Kind.NUM, listOf(ch("±")), "正负号", "Plus or minus"); for (x in "ABCDEF") c("$x", F, listOf(ch("$x")), "$x", "$x")
        c("next", Kind.EQ, emptyList(), "下一项", "Next field", listOf(floatArrayOf(12f, 5f, 12f, 19f), floatArrayOf(6f, 13f, 12f, 19f, 18f, 13f)))
        c("swap", Kind.EQ, emptyList(), "对调单位", "Swap units", listOf(floatArrayOf(8f, 19f, 8f, 5f), floatArrayOf(4f, 9f, 8f, 5f, 12f, 9f), floatArrayOf(16f, 5f, 16f, 19f), floatArrayOf(12f, 15f, 16f, 19f, 20f, 15f)))
    }
    val core = (0..9).map { "$it" }.toSet() + setOf("dot", "eq", "ac", "del", "add", "sub", "mul", "div")
    val flow = "shift deg ans up down sin cos tan ln log pow root inv fact abs lp rp pi e exp frac sq sqrt left right ac del pct div 7 8 9 mul 4 5 6 sub 1 2 3 add sd 0 dot eq".split(" ")
    val casio = "shift deg left up down right frac sqrt sq pow log ln abs inv root sin cos tan fact lp rp pct sd mplus 7 8 9 del ac 4 5 6 mul div 1 2 3 add sub 0 dot exp ans eq".split(" ")
    fun valid(a: List<String>?, d: List<String>) = if (a != null && a.size == d.size && a.all { it in all }) a else d
}

/** 外观。keys 分两套布局保存。 */
data class Look(
    val theme: String = "system", val accent: Int = 0xFFFF6900.toInt(), val layout: String = "flow", val r: Int = 62, val gap: Int = 8, val size: Int = 100, val kop: Int = 100,
    val fs: Int = 100, val font: String = "sys", val wt: Int = 400, 
    val speed: Int = 100, val bounce: Int = 22, val anim: Boolean = true, val haptic: Boolean = true, val flow: List<String> = Keys.flow, val casio: List<String> = Keys.casio,
    /** 显示区：算式和结果靠左 l、居中 c、靠右 r；上下位置 pad 贴近键盘、mid 居中、split 上下分开 */
    val ex: String = "r", val rx: String = "r", val vy: String = "pad",
    /** flat 扁平，glass 玻璃 */
    val skin: String = "flat",
    /** 壁纸：空的是没选过，p: 开头是照片，其余是预设 */
    val wall: String = "",
    /** 玻璃通透度 */
    val clear: Int = Frost.MID,
    /** 高级材质：扁平样式也用高斯模糊 */
    val frost: Boolean = true,
    /** 主题色跟着壁纸 */
    val auto: Boolean = true,
    /** 主题色跟着手机壁纸（安卓 12 以上） */
    val sys: Boolean = false,
    /** 模糊度，单位 dp，三种样式各记各的 */
    val blurFlat: Int = 22, val blurGlass: Int = 13, val blurLiquid: Int = 5,
    /** iOS 那种液态玻璃，和它的折射强度 */
    val liquid: Boolean = false, val bend: Int = 50,
    /** 液态玻璃的种类：miuix 或 ios。miuix 有自己的数值，same 是改用 iOS 那一套 */
    val kind: String = "miuix", val mxBlur: Int = 5, val mxClear: Int = 60, val mxBend: Int = 70, val shine: Int = 100, val same: Boolean = false,
) {
    /** 两种液态玻璃各自的数值；kind 是 ios，或者打开了同步，就读同一份 */
    private val own get() = kind != "ios" && !same
    val wetBlur get() = if (own) mxBlur else blurLiquid
    val wetClear get() = if (own) mxClear else clear
    val wetBend get() = if (own) mxBend else bend
    fun wetBlur(v: Int) = if (own) copy(mxBlur = v) else copy(blurLiquid = v)
    fun wetClear(v: Int) = if (own) copy(mxClear = v) else copy(clear = v)
    fun wetBend(v: Int) = if (own) copy(mxBend = v) else copy(bend = v)
    /** 正在用哪一种，没开是空的 */
    val wetKind get() = if (!wet) "" else if (kind == "ios") "ios" else "miuix"
    /** 改了就要重做玻璃底图的数值 */
    val feel get() = listOf(clear, blur, wetBlur, wetClear, wetBend, shine)
    val isGlass get() = skin != "flat"
    /** 卡片、弹窗和一般按键用的模糊 */
    val blur get() = if (isGlass) blurGlass else blurFlat
    val isCasio get() = layout == "casio"
    val keys get() = if (isCasio) casio else flow
    fun withKeys(k: List<String>) = if (isCasio) copy(casio = k) else copy(flow = k)
}
data class Rules(val deg: Boolean = true, val first: String = "auto", val fix: Int = -1, val sep: Boolean = false, val pct: Boolean = false)
class Preset(val name: String, val look: Look)
/** 一条历史记录 */
class Past(val c: List<Node>, val r: List<Node>, val pin: Boolean = false, val id: Long = ++last) { companion object { private var last = 0L } }
