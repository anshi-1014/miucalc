package io.github.anshi1014.miuicalc

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/** 换算核心：单位、进制、日期和几个小工具。只算数，不碰界面。单位换算全程用精确分数，最后才取位。 */
operator fun Q.div(o: Q) = Q.of(n * o.d, d * o.n)
operator fun Q.minus(o: Q) = this + (-o)
operator fun Q.compareTo(o: Q) = (n * o.d).compareTo(o.n * d)
fun q(s: String): Q { val i = s.indexOf('/'); if (i > 0) return q(s.take(i)) / q(s.drop(i + 1)); val b = BigDecimal(s); return if (b.scale() > 0) Q.of(b.unscaledValue(), BigInteger.TEN.pow(b.scale())) else Q.of(b.toBigIntegerExact()) }
private fun Q.dec(mc: MathContext): BigDecimal = BigDecimal(n).divide(BigDecimal(d), mc)
private val MC = MathContext(34, RoundingMode.HALF_UP)
private val ZERO = Q.of(0)
private val ONE = Q.of(1)
private val HUNDRED = Q.of(100)

/* ---------- 写成文字 ---------- */
object Fmt {
    private val LIMIT = BigDecimal("1e15")
    private const val SUP = "⁰¹²³⁴⁵⁶⁷⁸⁹"
    fun group(s: String, sep: Boolean): String {
        if (!sep) return s
        val neg = s.startsWith("−") || s.startsWith("-"); val t = if (neg) s.drop(1) else s; val w = t.substringBefore('.')
        val g = w.reversed().chunked(3).joinToString(",").reversed(); return (if (neg) s.take(1) else "") + g + t.drop(w.length)
    }
    /** 正在输入的数：原样显示，只换负号和加逗号 */
    fun typed(s: String, sep: Boolean) = group(s.replace('-', '−'), sep)
    /** 结果取 10 位有效数字；整数部分较长时整数位全部保留；太大太小用科学记数 */
    fun num(x: Q, sep: Boolean = false): String {
        if (x.n.signum() == 0) return "0"
        var b = x.dec(MathContext(10, RoundingMode.HALF_UP)); val e = b.precision() - b.scale() - 1
        if (e >= 15 || e < -9) {
            val m = b.stripTrailingZeros().movePointLeft(e).toPlainString(); return m.replace('-', '−') + "×10" + (if (e < 0) "⁻" else "") + "${kotlin.math.abs(e)}".map { SUP[it - '0'] }.joinToString("")
        }
        if (e >= 10) b = x.dec(MathContext(e + 1, RoundingMode.HALF_UP))
        return typed(b.stripTrailingZeros().toPlainString(), sep)
    }
    fun fixed(x: BigDecimal, places: Int, sep: Boolean) = if (x.abs() >= LIMIT) num(q(x.toPlainString()), sep) else typed(x.setScale(places, RoundingMode.HALF_UP).toPlainString(), sep)
    fun money(x: Q, sep: Boolean) = fixed(x.dec(MC), 2, sep)
    /** 外币金额：1 以上两位小数，更小的留 4 位有效数字 */
    fun cash(x: Q, sep: Boolean = false): String { val b = x.dec(MC); return if (b.signum() == 0) "0" else if (b.abs() >= BigDecimal.ONE) fixed(b, 2, sep) else sig(x, 4, sep) }
    fun sig(x: Q, n: Int, sep: Boolean = false): String { val b = x.dec(MathContext(n, RoundingMode.HALF_UP)); return if (b.signum() == 0) "0" else if (b.abs() >= LIMIT || b.abs() < BigDecimal("1e-9")) num(x) else typed(b.stripTrailingZeros().toPlainString(), sep) }
}

/* ---------- 单位 ---------- */
class U(val id: String, val zh: String, val en: String, val sym: String, k: String, off: String = "0") { val k = q(k); val off = q(off) }
class Measurement(val id: String, val a: String, val b: String, val units: List<U>, val min: Q? = null, val neg: Boolean = false) { fun unit(id: String) = units.find { it.id == id } }

object Units {
    private const val LB = "453.59237"
    val all = listOf(
        Measurement("length", "cm", "in", listOf(
            U("km", "千米", "Kilometre", "km", "1000"), U("m", "米", "Metre", "m", "1"), U("dm", "分米", "Decimetre", "dm", "0.1"), U("cm", "厘米", "Centimetre", "cm", "0.01"), U("mm", "毫米", "Millimetre", "mm", "0.001"), U("um", "微米", "Micrometre", "μm", "0.000001"), U("nm", "纳米", "Nanometre", "nm", "0.000000001"),
            U("in", "英寸", "Inch", "in", "0.0254"), U("ft", "英尺", "Foot", "ft", "0.3048"), U("yd", "码", "Yard", "yd", "0.9144"), U("mi", "英里", "Mile", "mi", "1609.344"), U("nmi", "海里", "Nautical mile", "nmi", "1852"),
            U("li", "里", "Li (Chinese)", "里", "500"), U("zhang", "丈", "Zhang (Chinese)", "丈", "10/3"), U("chi", "尺", "Chi (Chinese)", "尺", "1/3"), U("cun", "寸", "Cun (Chinese)", "寸", "1/30"), U("ly", "光年", "Light-year", "ly", "9460730472580800"),
        )),
        Measurement("mass", "kg", "lb", listOf(
            U("t", "吨", "Tonne", "t", "1000000"), U("kg", "千克", "Kilogram", "kg", "1000"), U("g", "克", "Gram", "g", "1"), U("mg", "毫克", "Milligram", "mg", "0.001"), U("ug", "微克", "Microgram", "μg", "0.000001"),
            U("lb", "磅", "Pound", "lb", LB), U("oz", "盎司", "Ounce", "oz", "28.349523125"), U("st", "英石", "Stone", "st", "6350.29318"), U("ston", "短吨（美）", "Short ton (US)", "ton", "907184.74"), U("lton", "长吨（英）", "Long ton (UK)", "long ton", "1016046.9088"), U("ct", "克拉", "Carat", "ct", "0.2"),
            U("jin", "斤", "Jin (Chinese)", "斤", "500"), U("liang", "两", "Liang (Chinese)", "两", "50"), U("kati", "司马斤", "Catty (Kati)", "catty", "604.78982"), U("tahil", "司马两", "Tael (Tahil)", "tael", "604.78982/16"),
        )),
        Measurement("area", "m2", "ft2", listOf(
            U("km2", "平方千米", "Square kilometre", "km²", "1000000"), U("ha", "公顷", "Hectare", "ha", "10000"), U("a", "公亩", "Are", "a", "100"), U("m2", "平方米", "Square metre", "m²", "1"), U("dm2", "平方分米", "Square decimetre", "dm²", "0.01"), U("cm2", "平方厘米", "Square centimetre", "cm²", "0.0001"), U("mm2", "平方毫米", "Square millimetre", "mm²", "0.000001"),
            U("mu", "亩", "Mu (Chinese)", "亩", "2000/3"), U("mi2", "平方英里", "Square mile", "mi²", "2589988.110336"), U("ac", "英亩", "Acre", "ac", "4046.8564224"), U("yd2", "平方码", "Square yard", "yd²", "0.83612736"), U("ft2", "平方英尺", "Square foot", "ft²", "0.09290304"), U("in2", "平方英寸", "Square inch", "in²", "0.00064516"),
        )),
        Measurement("time", "h", "min", listOf(
            U("y", "年（365 天）", "Year (365 days)", "yr", "31536000"), U("wk", "周", "Week", "wk", "604800"), U("d", "天", "Day", "d", "86400"), U("h", "小时", "Hour", "h", "3600"), U("min", "分钟", "Minute", "min", "60"), U("s", "秒", "Second", "s", "1"), U("ms", "毫秒", "Millisecond", "ms", "0.001"), U("us", "微秒", "Microsecond", "μs", "0.000001"), U("ns", "纳秒", "Nanosecond", "ns", "0.000000001"),
        )),
        Measurement("data", "GB", "MB", listOf(
            U("bit", "比特", "Bit", "bit", "1/8"), U("B", "字节", "Byte", "B", "1"), U("KB", "千字节（1000）", "Kilobyte (1000)", "KB", "1000"), U("MB", "兆字节（1000）", "Megabyte (1000)", "MB", "1000000"), U("GB", "吉字节（1000）", "Gigabyte (1000)", "GB", "1000000000"), U("TB", "太字节（1000）", "Terabyte (1000)", "TB", "1000000000000"), U("PB", "拍字节（1000）", "Petabyte (1000)", "PB", "1000000000000000"),
            U("KiB", "千字节（1024）", "Kibibyte (1024)", "KiB", "1024"), U("MiB", "兆字节（1024）", "Mebibyte (1024)", "MiB", "1048576"), U("GiB", "吉字节（1024）", "Gibibyte (1024)", "GiB", "1073741824"), U("TiB", "太字节（1024）", "Tebibyte (1024)", "TiB", "1099511627776"), U("PiB", "拍字节（1024）", "Pebibyte (1024)", "PiB", "1125899906842624"),
        )),
        Measurement("volume", "L", "mL", listOf(
            U("m3", "立方米", "Cubic metre", "m³", "1000"), U("dm3", "立方分米", "Cubic decimetre", "dm³", "1"), U("cm3", "立方厘米", "Cubic centimetre", "cm³", "0.001"), U("mm3", "立方毫米", "Cubic millimetre", "mm³", "0.000001"), U("L", "升", "Litre", "L", "1"), U("dL", "分升", "Decilitre", "dL", "0.1"), U("cL", "厘升", "Centilitre", "cL", "0.01"), U("mL", "毫升", "Millilitre", "mL", "0.001"),
            U("cup", "杯（250 毫升）", "Cup (250 mL)", "cup", "0.25"), U("tbsp", "汤匙（15 毫升）", "Tablespoon (15 mL)", "tbsp", "0.015"), U("tsp", "茶匙（5 毫升）", "Teaspoon (5 mL)", "tsp", "0.005"),
            U("ft3", "立方英尺", "Cubic foot", "ft³", "28.316846592"), U("in3", "立方英寸", "Cubic inch", "in³", "0.016387064"), U("yd3", "立方码", "Cubic yard", "yd³", "764.554857984"),
            U("galus", "加仑（美）", "Gallon (US)", "US gal", "3.785411784"), U("galuk", "加仑（英）", "Gallon (UK)", "UK gal", "4.54609"), U("cupus", "杯（美）", "Cup (US)", "US cup", "0.2365882365"), U("flus", "液量盎司（美）", "Fluid ounce (US)", "US fl oz", "0.0295735295625"), U("fluk", "液量盎司（英）", "Fluid ounce (UK)", "UK fl oz", "0.0284130625"),
        )),
        Measurement("speed", "kmh", "mph", listOf(
            U("ms", "米/秒", "Metre per second", "m/s", "1"), U("kmh", "千米/时", "Kilometre per hour", "km/h", "1/3.6"), U("kms", "千米/秒", "Kilometre per second", "km/s", "1000"), U("mph", "英里/时", "Mile per hour", "mph", "0.44704"), U("kn", "节", "Knot", "kn", "1852/3600"), U("fts", "英尺/秒", "Foot per second", "ft/s", "0.3048"), U("mach", "马赫（海平面 15°C）", "Mach (sea level, 15°C)", "Ma", "340.294"), U("c", "光速", "Speed of light", "c", "299792458"),
        )),
        Measurement("temp", "C", "F", listOf(
            U("C", "摄氏度", "Celsius", "°C", "1", "273.15"), U("F", "华氏度", "Fahrenheit", "°F", "5/9", "459.67"), U("K", "开尔文", "Kelvin", "K", "1"), U("R", "兰氏度", "Rankine", "°R", "5/9"),
        ), ZERO, true),
    )
    fun of(id: String) = all.find { it.id == id }
    fun base(x: Q, u: U) = (x + u.off) * u.k
    fun convert(x: Q, a: U, b: U) = if (a === b) x else base(x, a) / b.k - b.off
}

/* ---------- 进制 ---------- */
object Radix {
    val all = listOf(2, 8, 10, 16)
    const val BITS = 64
    fun ok(c: Char, r: Int) = Character.digit(c, r) >= 0
    fun parse(s: String, r: Int): BigInteger = if (s.isEmpty()) BigInteger.ZERO else BigInteger(s, r)
    fun text(v: BigInteger, r: Int) = v.toString(r).uppercase()
    /** 二进制和十六进制 4 位一组，八进制 3 位一组，十进制看设置 */
    fun show(s: String, r: Int, sep: Boolean) = when (r) { 2, 16 -> s.reversed().chunked(4).joinToString(" ").reversed(); 8 -> s.reversed().chunked(3).joinToString(" ").reversed(); else -> Fmt.group(s, sep) }
}

/* ---------- 日期（公历，安卓 7 没有 java.time，所以自己算） ---------- */
data class Day(val y: Int, val m: Int, val d: Int) : Comparable<Day> {
    val n: Long get() { val a = if (m <= 2) y - 1L else y.toLong(); val era = Math.floorDiv(a, 400L); val yoe = a - era * 400; val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1; return era * 146097 + yoe * 365 + yoe / 4 - yoe / 100 + doy - 719468 }
    /** 0 是星期日 */
    val week get() = Math.floorMod(n + 4, 7L).toInt()
    override fun compareTo(other: Day) = n.compareTo(other.n)
    override fun toString() = "$y-${"$m".padStart(2, '0')}-${"$d".padStart(2, '0')}"
    companion object {
        const val MIN = 1900; const val MAX = 2199
        fun len(y: Int, m: Int) = when (m) { 2 -> if (y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)) 29 else 28; 4, 6, 9, 11 -> 30; else -> 31 }
        fun safe(y: Int, m: Int, d: Int) = Day(y, m, minOf(d, len(y, m)))
        fun of(n0: Long): Day {
            val z = n0 + 719468; val era = Math.floorDiv(z, 146097L); val doe = z - era * 146097; val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100); val mp = (5 * doy + 2) / 153; val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
            return Day((yoe + era * 400 + if (m <= 2) 1 else 0).toInt(), m, (doy - (153 * mp + 2) / 5 + 1).toInt())
        }
        /** 从 a 到 b（a 不晚于 b）：几年、几个月、几天。月底对不上的，按那个月最后一天算。 */
        fun span(a: Day, b: Day): Triple<Int, Int, Int> {
            fun plus(k: Int): Day { val t = a.y * 12 + a.m - 1 + k; return safe(Math.floorDiv(t, 12), Math.floorMod(t, 12) + 1, a.d) }
            var k = (b.y - a.y) * 12 + b.m - a.m; if (plus(k) > b) k--
            return Triple(k / 12, k % 12, (b.n - plus(k).n).toInt())
        }
    }
}

/* ---------- 小工具：折扣、税、BMI、理财 ---------- */
class Field(val id: String, val zh: String, val en: String, val unit: String = "", val unitEn: String = unit, val def: String = "0", val max: Long = 999_999_999_999, val keep: Boolean = false, val places: Int = 2)
class Out(val zh: String, val en: String, val v: String, val vEn: String = v, val big: Boolean = false)
class Form(val zh: String, val en: String, val fields: List<Field>, val noteZh: String = "", val noteEn: String = "", val calc: (List<Q>, Boolean) -> List<Out>)

object Tools {
    private val price = Field("price", "原价", "Original price"); private val off = Field("off", "减", "Discount", "%", max = 100)
    private val amount = Field("amount", "金额", "Amount"); private val rate = Field("rate", "税率", "Tax rate", "%", def = "8", max = 100, keep = true)
    private val years = Field("years", "年限", "Term", "年", "years", max = 100, def = "10"); private val interest = Field("interest", "年利率", "Yearly rate", "%", max = 100, def = "4")
    private fun BigDecimal.q() = q(toPlainString())
    private fun cents(x: Q) = x.dec(MC).setScale(2, RoundingMode.HALF_UP).q()
    private const val SST_ZH = "默认是马来西亚 SST 服务税 8%，有些服务（例如餐饮）税率不同。点税率可以改，改过会记住。"; private const val SST_EN = "Starts at 8%, Malaysia's SST service tax. Some services, such as food and drink, have a different rate. Tap the rate to change it, and it's kept."

    fun bmi(cm: Q, kg: Q): BigDecimal? = if (cm.n.signum() == 0 || kg.n.signum() == 0) null else (kg * Q.of(10000) / (cm * cm)).dec(MC).setScale(1, RoundingMode.HALF_UP)
    private val classes = listOf("偏瘦" to "Underweight", "正常" to "Normal", "超重" to "Overweight", "肥胖" to "Obese")
    fun bmiClass(x: BigDecimal, asian: Boolean) = classes[(if (asian) listOf("18.5", "23", "27.5") else listOf("18.5", "25", "30")).count { x >= BigDecimal(it) }]

    private fun months(y: Q) = (y * Q.of(12)).dec(MC).setScale(0, RoundingMode.HALF_UP).toInt()
    private fun monthly(r: Q) = (r / Q.of(1200)).dec(MC)
    /** 每月复利，月底存入。返回到期总额。 */
    fun future(p: Q, m: Q, r: Q, y: Q): BigDecimal {
        val n = months(y); val i = monthly(r); val g = (BigDecimal.ONE + i).pow(n, MC); val a = if (i.signum() == 0) BigDecimal(n) else (g - BigDecimal.ONE).divide(i, MC)
        return p.dec(MC).multiply(g, MC) + m.dec(MC).multiply(a, MC)
    }
    /** 等额本息的每月还款 */
    fun payment(loan: Q, r: Q, y: Q): BigDecimal? {
        val n = months(y); if (n == 0) return null; val i = monthly(r); val l = loan.dec(MC); if (i.signum() == 0) return l.divide(BigDecimal(n), MC)
        val g = (BigDecimal.ONE + i).pow(n, MC); return l.multiply(i, MC).multiply(g, MC).divide(g - BigDecimal.ONE, MC)
    }
    private fun trim(x: Q) = Fmt.num(x)

    val all = mapOf(
        "discount" to listOf(Form("", "", listOf(price, off)) { (p, o), sep ->
            val save = cents(p * o / HUNDRED); val z = (HUNDRED - o) / Q.of(10)
            listOfNotNull(Out("折后价", "Final price", Fmt.money(cents(p) - save, sep), big = true), Out("省下", "You save", Fmt.money(save, sep)), Out("相当于", "", "${trim(z)} 折", "").takeIf { o > ZERO && o < HUNDRED })
        }),
        "tax" to listOf(
            Form("未含税", "Before tax", listOf(amount, rate), SST_ZH, SST_EN) { (a, r), sep -> val t = cents(a * r / HUNDRED); listOf(Out("含税总额", "Total with tax", Fmt.money(cents(a) + t, sep), big = true), Out("税额", "Tax", Fmt.money(t, sep))) },
            Form("已含税", "Tax included", listOf(amount, rate), SST_ZH, SST_EN) { (a, r), sep -> val b = cents(a / (ONE + r / HUNDRED)); listOf(Out("税前金额", "Before tax", Fmt.money(b, sep), big = true), Out("税额", "Tax", Fmt.money(cents(a) - b, sep))) },
        ),
        "bmi" to listOf(Form("", "", listOf(Field("cm", "身高", "Height", "厘米", "cm", max = 300, places = 1), Field("kg", "体重", "Weight", "公斤", "kg", max = 700, places = 1)), "给 18 岁以上的成人参考，不能代替医生的判断。两种标准的分界不同：国际是 25 和 30，亚洲是 23 和 27.5。", "A guide for adults aged 18 and over, not a medical opinion. The two scales use different limits: 25 and 30 worldwide, 23 and 27.5 for Asian adults.") { (h, w), _ ->
            val x = bmi(h, w); fun c(a: Boolean) = x?.let { bmiClass(it, a) } ?: ("—" to "—")
            listOf(Out("BMI", "BMI", x?.toPlainString() ?: "—", big = true), Out("国际标准（WHO）", "WHO scale", c(false).first, c(false).second), Out("亚洲标准", "Asian scale", c(true).first, c(true).second))
        }),
        "finance" to listOf(
            Form("存款", "Savings", listOf(Field("start", "本金", "Starting amount"), Field("monthly", "每月存入", "Added each month"), interest, years), "按每月复利、月底存入来算，只供参考。", "Assumes monthly compounding, with deposits at the end of each month. An estimate only.") { (p, m, r, y), sep ->
                val f = future(p, m, r, y); val put = (p + m * Q.of(months(y).toLong())).dec(MC); listOf(Out("到期总额", "Final balance", Fmt.fixed(f, 2, sep), big = true), Out("共存入", "Total paid in", Fmt.fixed(put, 2, sep)), Out("利息", "Interest earned", Fmt.fixed(f - put, 2, sep)))
            },
            Form("贷款", "Loan", listOf(Field("loan", "贷款金额", "Loan amount"), interest, years), "按等额本息（利息随余额减少）来算，只供参考，以银行的数字为准。", "Assumes equal monthly payments on a reducing balance. An estimate only. Your bank's figures apply.") { (l, r, y), sep ->
                val a = payment(l, r, y); val n = months(y); val t = a?.multiply(BigDecimal(n)); fun s(x: BigDecimal?) = x?.let { Fmt.fixed(it, 2, sep) } ?: "—"
                listOf(Out("每月还款", "Monthly payment", s(a), big = true), Out("总利息", "Total interest", s(t?.subtract(l.dec(MC)))), Out("总还款", "Total repaid", s(t)))
            },
        ),
    )
}

/* ---------- 换算首页的排布 ---------- */
object Arrange {
    /** 去掉不认识和重复的；没提到的（新加的换算）排到最后；至少留一个 */
    fun fix(all: List<String>, order: List<String>, hidden: List<String>): Pair<List<String>, List<String>> {
        val h = hidden.filter { it in all }.distinct(); val o = order.filter { it in all && it !in h }.distinct(); val r = o + all.filter { it !in o && it !in h }
        return if (r.isEmpty()) all to emptyList() else r to h
    }
}

/* ---------- 输入 ---------- */
object Typing {
    /** 返回新的文字；null 表示超过上限。fresh 时第一个数字会取代旧的数 */
    fun number(cur: String, key: String, fresh: Boolean, max: Long = 999_999_999_999_999, places: Int = 12, neg: Boolean = false): String? {
        val t = when (key) {
            "ac" -> return "0"
            "del" -> return if (cur.length <= 1 || (cur.length == 2 && cur[0] == '-')) "0" else cur.dropLast(1)
            "neg" -> return if (!neg) cur else if (cur.startsWith("-")) cur.drop(1) else "-$cur"
            "dot" -> if (places == 0) return cur else if (fresh) "0." else if ('.' in cur) return cur else "$cur."
            else -> if (fresh) key else { val z = cur.removePrefix("-"); if (z == "0") (if (cur.startsWith("-")) "-" else "") + key else cur + key }
        }.let { if (it.removePrefix("-").all { c -> c == '0' }) (if (it.startsWith("-")) "-0" else "0") else it }
        if (t.substringAfter('.', "").length > places || t.count { it.isDigit() } > 18) return cur
        return if (q(t.removePrefix("-").removeSuffix(".")) > Q.of(max)) null else t
    }
    fun value(s: String) = q(s.removeSuffix(".").ifEmpty { "0" })
}
