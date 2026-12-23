package io.github.anshi1014.miuicalc

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class Release(val version: String, val url: String, val notes: String)

/** 检查更新：只读 GitHub 上最新发布的版本号和说明，不送出任何资料 */
object Updates {
    private const val API = "https://api.github.com/repos/anshi-1014/miucalc/releases/latest"
    const val DAY = 24 * 3600 * 1000L

    /** a 是不是比 b 新。认得 2.1.1、v3.0.0、3.0.0-beta2 这几种写法，看不懂就当作不是 */
    fun newer(a: String, b: String): Boolean {
        val x = split(a) ?: return false; val y = split(b) ?: return false
        for (i in 0 until maxOf(x.first.size, y.first.size)) { val d = x.first.getOrElse(i) { 0 }.compareTo(y.first.getOrElse(i) { 0 }); if (d != 0) return d > 0 }
        return x.second > y.second
    }
    /** 正式版排在所有 beta 后面 */
    private fun split(v: String): Pair<List<Int>, Int>? {
        val t = v.trim().removePrefix("v"); val n = t.substringBefore('-').split('.').map { it.toIntOrNull() ?: return null }
        return n to if ('-' in t) t.substringAfter('-').filter { it.isDigit() }.take(6).toIntOrNull() ?: 0 else Int.MAX_VALUE
    }
    /** 查不到会丢出 IOException */
    suspend fun latest(mine: String): Release = withContext(Dispatchers.IO) {
        try {
            val o = JSONObject(Net.get(API, mine)); val u = o.getString("html_url"); if (!u.startsWith("https://github.com/")) throw IOException("url")
            Release(o.getString("tag_name").removePrefix("v"), u, o.optString("body").replace("**", "").replace("\\*", "*").replace(Regex("(?m)^#+ *"), "").replace("\r", "").trim())
        } catch (e: org.json.JSONException) { throw IOException(e) }
    }
}

/** 联网只有两件事会用到：检查更新和汇率 */
object Net {
    fun get(url: String, ver: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 8000; c.setRequestProperty("Accept", "application/json"); c.setRequestProperty("User-Agent", "Miucalc/$ver")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
}
