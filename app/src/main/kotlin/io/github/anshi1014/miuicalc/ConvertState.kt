package io.github.anshi1014.miuicalc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import java.math.BigInteger
import java.util.Calendar
import java.util.GregorianCalendar

/** 换算页的一个入口。图标是自己画的：线条加实心点 */
class Tool(val id: String, val zh: String, val en: String, line: String, dot: String = "") {
    val icon: ImageVector by lazy {
        ImageVector.Builder(id, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(addPathNodes(line), stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            if (dot.isNotEmpty()) addPath(addPathNodes(dot), fill = SolidColor(Color.Black))
        }.build()
    }
    companion object { val all = listOf(
        Tool("length", "长度", "Length", "M4.5 7.8h15a2 2 0 0 1 2 2v4.4a2 2 0 0 1-2 2h-15a2 2 0 0 1-2-2v-4.4a2 2 0 0 1 2-2z M6.9 7.8v2.8 M10.3 7.8v4.4 M13.7 7.8v2.8 M17.1 7.8v4.4"),
        Tool("mass", "质量", "Mass", "M12 3.4a2.5 2.5 0 1 1 0 5a2.5 2.5 0 1 1 0-5z M7.6 8.4h8.8a1.6 1.6 0 0 1 1.55 1.2l2 8.6a1.9 1.9 0 0 1-1.85 2.3h-12.2a1.9 1.9 0 0 1-1.85-2.3l2-8.6a1.6 1.6 0 0 1 1.55-1.2z"),
        Tool("area", "面积", "Area", "M6.2 3.8h11.6a2.4 2.4 0 0 1 2.4 2.4v11.6a2.4 2.4 0 0 1-2.4 2.4h-11.6a2.4 2.4 0 0 1-2.4-2.4v-11.6a2.4 2.4 0 0 1 2.4-2.4z M4 14.6l10.6-10.6 M9.4 20l10.6-10.6"),
        Tool("time", "时间", "Time", "M6.4 3.5h11.2 M6.4 20.5h11.2 M8 3.5v3.1c0 2.6 4 3.2 4 5.4s-4 2.8-4 5.4v3.1 M16 3.5v3.1c0 2.6-4 3.2-4 5.4s4 2.8 4 5.4v3.1"),
        Tool("data", "数据", "Data", "M5 6.2c0-1.7 3.1-2.9 7-2.9s7 1.2 7 2.9s-3.1 2.9-7 2.9s-7-1.2-7-2.9z M5 6.2v11.6c0 1.7 3.1 2.9 7 2.9s7-1.2 7-2.9v-11.6 M5 12c0 1.7 3.1 2.9 7 2.9s7-1.2 7-2.9"),
        Tool("volume", "体积", "Volume", "M5.4 3.6h13.2 M7 3.6v14a2.9 2.9 0 0 0 2.9 2.9h4.2a2.9 2.9 0 0 0 2.9-2.9v-14 M7 11.4c1.7-1 3.3-1 5 0s3.3 1 5 0 M7 7.4h2.6"),
        Tool("speed", "速度", "Speed", "M5.4 18.6a9.2 9.2 0 1 1 13.2 0 M12 13.2l3.8-4.6", "M12 11.5a1.7 1.7 0 1 1 0 3.4a1.7 1.7 0 1 1 0-3.4z"),
        Tool("temp", "温度", "Temperature", "M14.6 13.5v-7.6a2.6 2.6 0 0 0-5.2 0v7.6a4.5 4.5 0 1 0 5.2 0z M12 9v7", "M12 15.4a1.8 1.8 0 1 1 0 3.6a1.8 1.8 0 1 1 0-3.6z"),
        Tool("radix", "进制", "Number bases", "M7.6 5.6c2.2 0 3.4 2.6 3.4 6.4s-1.2 6.4-3.4 6.4s-3.4-2.6-3.4-6.4s1.2-6.4 3.4-6.4z M14.4 8.2l3-2.6v12.8 M14.6 18.4h5.4"),
        Tool("discount", "折扣", "Discount", "M12.3 3.6h6.5a1.6 1.6 0 0 1 1.6 1.6v6.5a2 2 0 0 1-.6 1.4l-6.9 6.9a2 2 0 0 1-2.8 0l-6.1-6.1a2 2 0 0 1 0-2.8l6.9-6.9a2 2 0 0 1 1.4-.6z", "M16.2 6.4a1.4 1.4 0 1 1 0 2.8a1.4 1.4 0 1 1 0-2.8z"),
        Tool("tax", "税", "Tax", "M5.4 5.2a1.7 1.7 0 0 1 1.7-1.7h9.8a1.7 1.7 0 0 1 1.7 1.7v15.3l-2.2-1.6l-2.2 1.6l-2.2-1.6l-2.2 1.6l-2.2-1.6l-2.2 1.6z M14.6 8l-5.2 6.4", "M9.6 7.2a1.25 1.25 0 1 1 0 2.5a1.25 1.25 0 1 1 0-2.5z M14.4 12.7a1.25 1.25 0 1 1 0 2.5a1.25 1.25 0 1 1 0-2.5z"),
        Tool("bmi", "BMI", "BMI", "M6.6 3.8h10.8a2.8 2.8 0 0 1 2.8 2.8v10.8a2.8 2.8 0 0 1-2.8 2.8h-10.8a2.8 2.8 0 0 1-2.8-2.8v-10.8a2.8 2.8 0 0 1 2.8-2.8z M7.6 11.6a4.6 4.6 0 0 1 8.8 0z M12 11.4l1.3-2.2"),
        Tool("date", "日期", "Date", "M6 5.3h12a2.4 2.4 0 0 1 2.4 2.4v10.4a2.4 2.4 0 0 1-2.4 2.4h-12a2.4 2.4 0 0 1-2.4-2.4v-10.4a2.4 2.4 0 0 1 2.4-2.4z M3.6 10h16.8 M8 3.4v3.6 M16 3.4v3.6", "M15.6 14.1a1.5 1.5 0 1 1 0 3a1.5 1.5 0 1 1 0-3z"),
        Tool("finance", "理财", "Finance", "M3.8 3.8v14a2.4 2.4 0 0 0 2.4 2.4h14 M7.6 15.4l3.8-4.4l3.2 2.8l5.2-6.4 M15.8 7.2h4.2v4.2"),
        Tool("money", "汇率", "Currency", "M12 3.2a8.8 8.8 0 1 1 0 17.6a8.8 8.8 0 1 1 0-17.6z M14.9 9.2c-.4-1.1-1.5-1.8-2.9-1.8c-1.7 0-2.9.9-2.9 2.2c0 3.1 6 1.6 6 4.8c0 1.3-1.3 2.2-3.1 2.2c-1.6 0-2.8-.8-3.1-2 M12 5.9v1.5 M12 16.6v1.5"),
    ); fun of(id: String) = all.first { it.id == id } }
}

/** 换算页的数据。只有单位、模式和税率会存下来，输入的数字不存。 */
class ConvState(private val s: CalcState) {
    var tool by mutableStateOf("length")
    val unit = mutableStateMapOf<String, String>()
    val mode = mutableStateMapOf<String, Int>()
    val text = mutableStateMapOf<String, String>()
    private val active = mutableStateMapOf<String, Int>()
    /** 换到另一行时，那一行先保留完整精度，改动后才用文字 */
    private val exact = mutableStateMapOf<String, Q>()
    private var fresh = true

    /* 首页排布 */
    val order = mutableStateListOf<String>().apply { addAll(Tool.all.map { it.id }) }
    val hidden = mutableStateListOf<String>()
    var editing by mutableStateOf(false)
    fun place(o: List<String>, h: List<String>) { val (a, b) = Arrange.fix(Tool.all.map { it.id }, o, h); order.clear(); order.addAll(a); hidden.clear(); hidden.addAll(b) }
    fun move(id: String, to: Int) { val i = order.indexOf(id); val j = to.coerceIn(order.indices); if (i >= 0 && i != j) { order.removeAt(i); order.add(j, id) } }
    fun toggle(id: String) {
        if (id in hidden) { hidden.remove(id); order.add(id) } else if (order.size == 1) return s.toast("至少要留一个", "Keep at least one") else { order.remove(id); hidden.add(id) }
        s.save()
    }
    fun reset() { place(emptyList(), emptyList()); frame = 1; round.clear(); s.save() }
    /** 图标外框：0 无框，1 有框，2 整块；-1 是以前的用户还没选过，照旧 */
    var frame by mutableIntStateOf(1)
    val frameNow get() = if (frame >= 0) frame else if (s.look.isGlass) 1 else 0
    /** 有框和整块的圆角各记各的，百分比 */
    val round = mutableStateMapOf<Int, Int>()
    fun corner(f: Int) = round[f] ?: if (f == 2) 30 else 46
    fun edit(on: Boolean) { editing = on; if (!on) s.save() }

    /* 汇率：打开汇率页才更新，一小时内不重复拿 */
    var rates by mutableStateOf<Rates?>(null)
    var busy by mutableStateOf(false); private set
    var offline by mutableStateOf(false); private set
    var saveRates: (Rates) -> Unit = {}
    suspend fun refresh(ver: String, force: Boolean = false) {
        if (busy || (!force && !offline && rates.let { it != null && System.currentTimeMillis() - it.at in 0 until Rates.HOUR })) return
        busy = true
        try {
            val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val a = org.json.JSONArray(Net.get(Rates.URL, ver)); Rates.of(System.currentTimeMillis(), (0 until a.length()).map { i -> val o = a.getJSONObject(i); Triple(o.getString("quote"), o.get("rate").toString(), o.getString("date")) }, ::currency)
            }
            if (r != null) { rates = r; saveRates(r) }; offline = r == null
        } catch (_: java.io.IOException) { offline = true } catch (_: org.json.JSONException) { offline = true } finally { busy = false }
    }
    /** 同时显示的几种货币，按勾选的先后排 */
    val cash = mutableStateListOf<String>().apply { addAll(CASH) }
    fun cashNow(m: Measurement) = cash.filter { m.unit(it) != null }.let { l -> if (l.size >= 2) l else (l + CASH).distinct().filter { m.unit(it) != null }.take(2) }
    fun toggleCash(m: Measurement, code: String) {
        val l = cashNow(m); val i = l.indexOf(code); val on = act("money").coerceIn(l.indices)
        if (i < 0) { cash.clear(); cash.addAll(l + code); return s.save() }
        if (l.size <= 2) return s.toast("至少要留两种货币", "Keep at least two currencies")
        if (i == on) choose(m, if (i == 0) 1 else 0)
        val keep = l[act("money").coerceIn(l.indices)]; cash.clear(); cash.addAll(l - code); active["money"] = cash.indexOf(keep); s.save()
    }
    fun measure(id: String = tool): Measurement? = if (id == "money") rates?.m else Units.of(id)
    private fun show(m: Measurement, x: Q, sep: Boolean = false) = if (m.id == "money") Fmt.cash(x, sep) else Fmt.num(x, sep)

    fun open(id: String) { tool = id; fresh = true }
    fun act(id: String = tool) = active[id] ?: if (id == "radix") 2 else 0
    fun modeOf(id: String = tool) = mode[id] ?: 0
    fun setMode(i: Int) { mode[tool] = i; active[tool] = 0; fresh = true; s.save() }
    private fun tooBig(max: Long) { val n = Fmt.group("$max", true); s.toast("最大是 $n", "The maximum is $n") }

    /* 单位 */
    fun units(m: Measurement, side: Int): U { if (m.id == "money") { val l = cashNow(m); return m.unit(l[side.coerceIn(l.indices)])!! }; val d = if (side == 0) m.a else m.b; return m.unit(unit["${m.id}.$side"] ?: d) ?: m.unit(d) ?: m.units[side] }
    fun setUnit(m: Measurement, side: Int, id: String) { if (units(m, 1 - side).id == id) unit["${m.id}.${1 - side}"] = units(m, side).id; unit["${m.id}.$side"] = id; s.save() }
    fun swap(m: Measurement) { val a = units(m, 0).id; val b = units(m, 1).id; unit["${m.id}.0"] = b; unit["${m.id}.1"] = a; s.save() }
    fun input(m: Measurement): Q = exact[m.id] ?: Typing.value(text[m.id] ?: "1")
    /** 低于绝对零度时是 null */
    fun valueIn(m: Measurement, to: U): Q? { val x = input(m); val u = units(m, act(m.id)); return if (m.min != null && Units.base(x, u) < m.min) null else Units.convert(x, u, to) }
    fun shown(m: Measurement, side: Int): String { val sep = s.rules.sep; if (side == act(m.id) && exact[m.id] == null) return Fmt.typed(text[m.id] ?: "1", sep); return valueIn(m, units(m, side))?.let { show(m, it, sep) } ?: "—" }
    fun text(m: Measurement, to: U) = valueIn(m, to)?.let { show(m, it, s.rules.sep) } ?: "—"
    fun choose(m: Measurement, side: Int) {
        if (side == act(m.id)) return; val v = valueIn(m, units(m, side)) ?: return
        val t = show(m, v).replace('−', '-'); exact[m.id] = v; text[m.id] = if (t.all { it.isDigit() || it in "-." }) t else "0"; active[m.id] = side; fresh = true
    }

    /* 进制 */
    var radix: BigInteger by mutableStateOf(BigInteger.TEN); private set
    fun radixOf() = Radix.all[act("radix")]

    /* 日期 */
    var from by mutableStateOf(today()); var to by mutableStateOf(today())
    var picking by mutableIntStateOf(0)
    fun daysText() = text["date.days"] ?: "30"
    fun target(): Day? { val n = from.n + Typing.value(daysText()).n.toLong(); return if (n in Day(Day.MIN, 1, 1).n..Day(Day.MAX, 12, 31).n) Day.of(n) else null }

    /* 表单 */
    fun form(m: Int = modeOf()) = Tools.all[tool]!!.let { it[m.coerceIn(it.indices)] }
    fun raw(f: Field) = text["$tool.${f.id}"] ?: f.def
    fun outs(m: Int = modeOf()) = form(m).let { f -> f.calc(f.fields.map { Typing.value(raw(it)) }, s.rules.sep) }
    fun pick(i: Int) { active[tool] = i; fresh = true }

    fun press(key: String) {
        val was = fresh; fresh = false
        when (tool) {
            "radix" -> {
                val r = radixOf()
                when (key) {
                    "next" -> pick((act() + 1) % 4); "ac" -> radix = BigInteger.ZERO; "del" -> radix = if (was) BigInteger.ZERO else radix.divide(BigInteger.valueOf(r.toLong()))
                    else -> if (key.all { Radix.ok(it, r) }) { val n = Radix.parse((if (was) "" else Radix.text(radix, r)) + key, r); if (n.bitLength() > Radix.BITS) s.toast("最多 ${Radix.BITS} 位二进制", "Up to ${Radix.BITS} bits") else radix = n }
                }
            }
            "date" -> { if (key == "next") return; Typing.number(daysText(), key, was, 99999, 0, true)?.let { text["date.days"] = it } ?: tooBig(99999) }
            in Tools.all -> {
                val f = form(); if (key == "next") return pick((act() + 1) % f.fields.size); val x = f.fields[act().coerceIn(f.fields.indices)]
                val n = Typing.number(raw(x), key, was, x.max, x.places) ?: return tooBig(x.max); text["$tool.${x.id}"] = n; if (x.keep) s.save()
            }
            else -> {
                val m = measure() ?: return; if (key == "next") return if (m.id == "money") choose(m, (act() + 1) % cashNow(m).size) else swap(m)
                val n = Typing.number(text[m.id] ?: "1", key, was, neg = m.neg) ?: return tooBig(999_999_999_999_999); exact.remove(m.id); text[m.id] = n
            }
        }
    }
    /** 要存下来的文字，例如税率 */
    val kept get() = Tools.all.flatMap { (t, f) -> f.flatMap { it.fields }.filter { it.keep }.map { "$t.${it.id}" } }.toSet()
    companion object { val CASH = listOf("MYR", "SGD", "USD", "CNY"); fun today() = GregorianCalendar().let { Day(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH)) } }
}
