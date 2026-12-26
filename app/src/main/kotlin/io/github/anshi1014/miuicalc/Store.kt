package io.github.anshi1014.miuicalc

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** 存在手机本地，不会上传 */
class Store(private val ctx: Context) {
    private val p: SharedPreferences = ctx.getSharedPreferences("calc", Context.MODE_PRIVATE)

    private fun nodes(c: List<Node>): JSONArray = JSONArray().apply { c.forEach { n -> put(JSONObject().put("t", n.t.name).put("v", n.v).put("s", JSONArray().apply { n.s.forEach { put(nodes(it.c)) } })) } }
    private fun nodes(a: JSONArray): List<Node> = (0 until a.length()).map { i -> val o = a.getJSONObject(i); val s = o.getJSONArray("s"); Node(T.valueOf(o.getString("t")), o.getString("v"), (0 until s.length()).map { nodes(s.getJSONArray(it)) }) }
    private fun look(l: Look) = JSONObject().put("theme", l.theme).put("accent", l.accent).put("layout", l.layout).put("r", l.r).put("gap", l.gap).put("size", l.size).put("kop", l.kop).put("fs", l.fs).put("font", l.font).put("wt", l.wt).put("speed", l.speed).put("bounce", l.bounce).put("anim", l.anim).put("haptic", l.haptic).put("flow", l.flow.joinToString(" ")).put("casio", l.casio.joinToString(" ")).put("ex", l.ex).put("rx", l.rx).put("vy", l.vy).put("skin", l.skin).put("wall", l.wall).put("clear", l.clear).put("frost", l.frost).put("auto", l.auto).put("sys", l.sys).put("blurFlat", l.blurFlat).put("blurGlass", l.blurGlass).put("blurLiquid", l.blurLiquid).put("liquid", l.liquid).put("bend", l.bend).put("kind", l.kind).put("mxBlur", l.mxBlur).put("mxClear", l.mxClear).put("mxBend", l.mxBend).put("shine", l.shine).put("same", l.same)
    private fun look(o: JSONObject): Look { val d = Look(); return Look(o.optString("theme", d.theme), o.optInt("accent", d.accent), o.optString("layout", d.layout), o.optInt("r", d.r), o.optInt("gap", d.gap), o.optInt("size", d.size), o.optInt("kop", d.kop), o.optInt("fs", d.fs), o.optString("font", d.font), o.optInt("wt", d.wt), o.optInt("speed", d.speed), o.optInt("bounce", d.bounce), o.optBoolean("anim", true), o.optBoolean("haptic", true), Keys.valid(o.optString("flow").split(" "), Keys.flow), Keys.valid(o.optString("casio").split(" "), Keys.casio), one(o, "ex", "lcr", d.ex), one(o, "rx", "lcr", d.rx), o.optString("vy").takeIf { it in setOf("pad", "mid", "split") } ?: d.vy, if (o.optString("skin", "flat") == "flat") "flat" else "glass", o.optString("wall", if (o.optBoolean("bg")) "p:old" else ""), o.optInt("clear", d.clear).coerceIn(0, 100), o.optBoolean("frost", true), o.optBoolean("auto", false), o.optBoolean("sys", false),
        // 3.1 以前通透度会顺便把模糊变轻，换算成现在的模糊度，看起来才一样
        o.optInt("blurFlat", d.blurFlat).coerceIn(0, 40), o.optInt("blurGlass", Frost.oldBlur(o.optInt("clear", d.clear).coerceIn(0, 100))).coerceIn(0, 40), o.optInt("blurLiquid", d.blurLiquid).coerceIn(0, 20), o.optBoolean("liquid", false), o.optInt("bend", d.bend).coerceIn(0, 100),
        // 4.0 以前只有 iOS 玻璃：正在用的，或者调过它的，更新后照旧；没碰过的才换成 miuix
        o.optString("kind").takeIf { it == "ios" || it == "miuix" } ?: if (o.optBoolean("liquid", false) || o.optInt("blurLiquid", d.blurLiquid) != d.blurLiquid || o.optInt("bend", d.bend) != d.bend) "ios" else "miuix",
        o.optInt("mxBlur", d.mxBlur).coerceIn(0, 20), o.optInt("mxClear", d.mxClear).coerceIn(0, 100), o.optInt("mxBend", d.mxBend).coerceIn(0, 100), o.optInt("shine", d.shine).coerceIn(1, 200), o.optBoolean("same", false)) }
    private fun one(o: JSONObject, k: String, ok: String, d: String) = o.optString(k).takeIf { it.length == 1 && it in ok } ?: d

    /** 上次的汇率另外存，没网时用 */
    private fun rates(t: String): Rates? { val o = JSONObject(t); val r = o.getJSONObject("r"); val d = o.getJSONObject("d"); return Rates.of(o.getLong("at"), r.keys().asSequence().map { Triple(it, r.getString(it), d.optString(it)) }.toList(), ::currency) }
    fun save(r: Rates) { p.edit().putString("rates", JSONObject().put("at", r.at).put("r", JSONObject(r.rate)).put("d", JSONObject(r.date)).toString()).apply() }

    fun save(s: CalcState) {
        val o = JSONObject().put("lang", s.lang).put("look", look(s.look)).put("open", s.open).put("icon", s.icon).put("egged", s.egged).put("expr", nodes(s.ed.root.c))
        s.rules.let { o.put("rules", JSONObject().put("deg", it.deg).put("first", it.first).put("fix", it.fix).put("sep", it.sep).put("pct", it.pct)) }
        o.put("vars", JSONObject().apply { s.vars.forEach { (k, v) -> put(k, Engine.pack(v)) } }); s.ans?.let { o.put("ans", Engine.pack(it)) }
        o.put("hist", JSONArray().apply { s.past.forEach { put(JSONObject().put("c", nodes(it.c)).put("r", nodes(it.r)).put("pin", it.pin)) } })
        o.put("presets", JSONArray().apply { s.presets.forEach { put(JSONObject().put("n", it.name).put("l", look(it.look))) } })
        o.put("photos", JSONArray().apply { s.photos.forEach { put(JSONObject().put("id", it.id).put("blur", it.blur).put("dim", it.dim).put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("z", it.z.toDouble())) } })
        s.conv.let { c -> o.put("conv", JSONObject().put("unit", JSONObject(c.unit.toMap())).put("mode", JSONObject(c.mode.toMap())).put("text", JSONObject(c.text.filterKeys { it in c.kept })).put("order", c.order.joinToString(" ")).put("hidden", c.hidden.joinToString(" ")).put("cash", c.cash.joinToString(" ")).put("frame", c.frame).put("corner1", c.corner(1)).put("corner2", c.corner(2))) }
        o.put("update", JSONObject().put("auto", s.auto).put("checked", s.checked).put("skip", s.skip).apply { s.found?.let { put("v", it.version).put("url", it.url).put("notes", it.notes) } })
        p.edit().putString("state", o.toString()).apply()
    }
    fun load(s: CalcState) {
        val o = try { JSONObject(p.getString("state", null) ?: return) } catch (_: Exception) { return }
        fun part(f: () -> Unit) { try { f() } catch (_: Exception) {} }       // 一项坏了不影响其他
        part { s.lang = o.optString("lang", "system") }; part { s.look = look(o.getJSONObject("look")) }; part { s.open = o.optBoolean("open"); s.icon = o.optString("icon"); s.egged = o.optBoolean("egged") }
        part { val r = o.getJSONObject("rules"); s.rules = Rules(r.getBoolean("deg"), r.getString("first"), r.getInt("fix"), r.getBoolean("sep"), r.getBoolean("pct")) }
        part { val v = o.getJSONObject("vars"); v.keys().forEach { s.vars[it] = Engine.unpack(v.getString(it)) } }; part { if (o.has("ans")) s.ans = Engine.unpack(o.getString("ans")) }
        part { val h = o.getJSONArray("hist"); for (i in 0 until h.length()) h.getJSONObject(i).let { s.past += Past(nodes(it.getJSONArray("c")), nodes(it.getJSONArray("r")), it.optBoolean("pin")) } }
        part { val h = o.getJSONArray("presets"); for (i in 0 until h.length()) h.getJSONObject(i).let { s.presets += Preset(it.getString("n"), look(it.getJSONObject("l"))) } }
        part { val c = o.optJSONObject("conv") ?: return@part; s.conv.place(c.optString("order").split(" "), c.optString("hidden").split(" ")); val u = c.getJSONObject("unit"); u.keys().forEach { s.conv.unit[it] = u.getString(it) }; val m = c.getJSONObject("mode"); m.keys().forEach { s.conv.mode[it] = m.getInt(it) }; val t = c.getJSONObject("text"); t.keys().forEach { k -> if (k in s.conv.kept) { val v = t.getString(k); Typing.value(v); s.conv.text[k] = v } } }
        part {
            val c = o.optJSONObject("conv"); s.conv.frame = c?.optInt("frame", -1)?.coerceIn(-1, 2) ?: -1; for (i in 1..2) c?.optInt("corner$i", -1)?.let { if (it in 0..100) s.conv.round[i] = it }
            val was = listOfNotNull(s.conv.unit["money.0"], s.conv.unit["money.1"]); val list = c?.optString("cash").orEmpty().split(" ").filter { it in Rates.CODES }.distinct().ifEmpty { (was + ConvState.CASH).filter { it in Rates.CODES }.distinct().take(maxOf(4, was.size)) }; s.conv.cash.clear(); s.conv.cash.addAll(list)
        }
        part { val u = o.optJSONObject("update") ?: return@part; s.auto = u.optBoolean("auto", true); s.checked = u.optLong("checked"); s.skip = u.optString("skip"); if (u.has("v")) s.found = Release(u.getString("v"), u.getString("url"), u.optString("notes")) }
        part {
            if (o.has("photos")) { val a = o.getJSONArray("photos"); for (i in 0 until a.length()) a.getJSONObject(i).let { x -> if (Walls.file(ctx, x.getString("id")).exists()) s.photos += Photo(x.getString("id"), x.optInt("blur", 12), x.optInt("dim", 45), x.optDouble("x", .5).toFloat(), x.optDouble("y", .5).toFloat(), x.optDouble("z", 1.0).toFloat()) } }
            else { // 3.0 以前只有一张背景图，搬进照片列表
                val was = java.io.File(ctx.filesDir, "bg.jpg"); val now = Walls.file(ctx, "old"); if (was.exists()) was.renameTo(now); val l = o.optJSONObject("look")
                if (now.exists()) s.photos += Photo("old", l?.optInt("blur", 12) ?: 12, l?.optInt("dim", 45) ?: 45)
            }
        }
        part { s.conv.rates = rates(p.getString("rates", null) ?: return@part) }
        part { s.ed.reset(nodes(o.getJSONArray("expr"))) }
    }
}

/** 货币的中英文名字用系统自带的 */
fun currency(c: String): Pair<String, String> = try { java.util.Currency.getInstance(c).let { it.getDisplayName(java.util.Locale.SIMPLIFIED_CHINESE) to it.getDisplayName(java.util.Locale.ENGLISH) } } catch (_: IllegalArgumentException) { c to c }
