package io.github.anshi1014.miuicalc

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** 存在手机本地，不会上传 */
class Store(ctx: Context) {
    private val p: SharedPreferences = ctx.getSharedPreferences("calc", Context.MODE_PRIVATE)

    private fun nodes(c: List<Node>): JSONArray = JSONArray().apply { c.forEach { n -> put(JSONObject().put("t", n.t.name).put("v", n.v).put("s", JSONArray().apply { n.s.forEach { put(nodes(it.c)) } })) } }
    private fun nodes(a: JSONArray): List<Node> = (0 until a.length()).map { i -> val o = a.getJSONObject(i); val s = o.getJSONArray("s"); Node(T.valueOf(o.getString("t")), o.getString("v"), (0 until s.length()).map { nodes(s.getJSONArray(it)) }) }
    private fun look(l: Look) = JSONObject().put("theme", l.theme).put("accent", l.accent).put("layout", l.layout).put("r", l.r).put("gap", l.gap).put("size", l.size).put("kop", l.kop).put("fs", l.fs).put("font", l.font).put("wt", l.wt).put("bg", l.bg).put("blur", l.blur).put("dim", l.dim).put("speed", l.speed).put("bounce", l.bounce).put("anim", l.anim).put("haptic", l.haptic).put("flow", l.flow.joinToString(" ")).put("casio", l.casio.joinToString(" ")).put("ex", l.ex).put("rx", l.rx).put("vy", l.vy).put("skin", l.skin)
    private fun look(o: JSONObject): Look { val d = Look(); return Look(o.optString("theme", d.theme), o.optInt("accent", d.accent), o.optString("layout", d.layout), o.optInt("r", d.r), o.optInt("gap", d.gap), o.optInt("size", d.size), o.optInt("kop", d.kop), o.optInt("fs", d.fs), o.optString("font", d.font), o.optInt("wt", d.wt), o.optBoolean("bg"), o.optInt("blur", d.blur), o.optInt("dim", d.dim), o.optInt("speed", d.speed), o.optInt("bounce", d.bounce), o.optBoolean("anim", true), o.optBoolean("haptic", true), Keys.valid(o.optString("flow").split(" "), Keys.flow), Keys.valid(o.optString("casio").split(" "), Keys.casio), one(o, "ex", "lcr", d.ex), one(o, "rx", "lcr", d.rx), o.optString("vy").takeIf { it in setOf("pad", "mid", "split") } ?: d.vy, o.optString("skin").takeIf { it in setOf("glass", "lite") } ?: "flat") }
    private fun one(o: JSONObject, k: String, ok: String, d: String) = o.optString(k).takeIf { it.length == 1 && it in ok } ?: d

    fun save(s: CalcState) {
        val o = JSONObject().put("lang", s.lang).put("look", look(s.look)).put("open", s.open).put("expr", nodes(s.ed.root.c))
        s.rules.let { o.put("rules", JSONObject().put("deg", it.deg).put("first", it.first).put("fix", it.fix).put("sep", it.sep).put("pct", it.pct)) }
        o.put("vars", JSONObject().apply { s.vars.forEach { (k, v) -> put(k, Engine.pack(v)) } }); s.ans?.let { o.put("ans", Engine.pack(it)) }
        o.put("hist", JSONArray().apply { s.past.forEach { put(JSONObject().put("c", nodes(it.c)).put("r", nodes(it.r))) } })
        o.put("presets", JSONArray().apply { s.presets.forEach { put(JSONObject().put("n", it.name).put("l", look(it.look))) } })
        s.conv.let { c -> o.put("conv", JSONObject().put("unit", JSONObject(c.unit.toMap())).put("mode", JSONObject(c.mode.toMap())).put("text", JSONObject(c.text.filterKeys { it in c.kept })).put("order", c.order.joinToString(" ")).put("hidden", c.hidden.joinToString(" "))) }
        o.put("update", JSONObject().put("auto", s.auto).put("checked", s.checked).put("skip", s.skip).apply { s.found?.let { put("v", it.version).put("url", it.url).put("notes", it.notes) } })
        p.edit().putString("state", o.toString()).apply()
    }
    fun load(s: CalcState) {
        val o = try { JSONObject(p.getString("state", null) ?: return) } catch (_: Exception) { return }
        fun part(f: () -> Unit) { try { f() } catch (_: Exception) {} }       // 一项坏了不影响其他
        part { s.lang = o.optString("lang", "system") }; part { s.look = look(o.getJSONObject("look")) }; part { s.open = o.optBoolean("open") }
        part { val r = o.getJSONObject("rules"); s.rules = Rules(r.getBoolean("deg"), r.getString("first"), r.getInt("fix"), r.getBoolean("sep"), r.getBoolean("pct")) }
        part { val v = o.getJSONObject("vars"); v.keys().forEach { s.vars[it] = Engine.unpack(v.getString(it)) } }; part { if (o.has("ans")) s.ans = Engine.unpack(o.getString("ans")) }
        part { val h = o.getJSONArray("hist"); for (i in 0 until h.length()) h.getJSONObject(i).let { s.past += Past(nodes(it.getJSONArray("c")), nodes(it.getJSONArray("r"))) } }
        part { val h = o.getJSONArray("presets"); for (i in 0 until h.length()) h.getJSONObject(i).let { s.presets += Preset(it.getString("n"), look(it.getJSONObject("l"))) } }
        part { val c = o.optJSONObject("conv") ?: return@part; s.conv.place(c.optString("order").split(" "), c.optString("hidden").split(" ")); val u = c.getJSONObject("unit"); u.keys().forEach { s.conv.unit[it] = u.getString(it) }; val m = c.getJSONObject("mode"); m.keys().forEach { s.conv.mode[it] = m.getInt(it) }; val t = c.getJSONObject("text"); t.keys().forEach { k -> if (k in s.conv.kept) { val v = t.getString(k); Typing.value(v); s.conv.text[k] = v } } }
        part { val u = o.optJSONObject("update") ?: return@part; s.auto = u.optBoolean("auto", true); s.checked = u.optLong("checked"); s.skip = u.optString("skip"); if (u.has("v")) s.found = Release(u.getString("v"), u.getString("url"), u.optString("notes")) }
        part { s.ed.reset(nodes(o.getJSONArray("expr"))) }
    }
}
