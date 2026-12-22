package io.github.anshi1014.miuicalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvertTest {
    private fun c(kind: String, x: String, a: String, b: String): String { val m = Units.of(kind)!!; return Fmt.num(Units.convert(q(x), m.unit(a)!!, m.unit(b)!!)) }
    private fun outs(tool: String, mode: Int, vararg v: String, sep: Boolean = false) = Tools.all[tool]!![mode].calc(v.map { q(it) }, sep).associate { it.zh to it.v }

    @Test fun units() {
        val rows = """
            length 1 in cm 2.54|length 1 mi km 1.609344|length 1 nmi m 1852|length 5 ft m 1.524|length 1 cm in 0.3937007874|length 1 li m 500|length 3 chi m 1|length 1 ly km 9460730472581|length 1 km nm 1000000000000|length 1 nm km 1×10⁻¹²
            mass 1 kg lb 2.204622622|mass 1 lb g 453.59237|mass 16 oz lb 1|mass 14 lb st 1|mass 2000 lb ston 1|mass 2240 lb lton 1|mass 1 jin g 500|mass 10 liang jin 1|mass 1 kati g 604.78982|mass 16 tahil kati 1|mass 5 ct g 1
            area 1 ac m2 4046.856422|area 640 ac mi2 1|area 1 ha mu 15|area 9 ft2 yd2 1|area 144 in2 ft2 1|area 1000 ft2 m2 92.90304|area 1 km2 ha 100
            time 1 y d 365|time 1 wk h 168|time 1.5 h min 90|time 1 d s 86400|time 1 s ns 1000000000
            data 8 bit B 1|data 1 GB MB 1000|data 1 GiB MiB 1024|data 256 GB GiB 238.4185791|data 1 TB TiB 0.9094947018
            volume 1 m3 L 1000|volume 1 galus L 3.785411784|volume 1 galuk L 4.54609|volume 128 flus galus 1|volume 160 fluk galuk 1|volume 16 cupus galus 1|volume 1 cup tbsp 16.66666667|volume 3 tsp tbsp 1|volume 1728 in3 ft3 1|volume 27 ft3 yd3 1
            speed 100 kmh mph 62.13711922|speed 36 kmh ms 10|speed 1 kn kmh 1.852|speed 1 c kms 299792.458
            temp 100 C F 212|temp 32 F C 0|temp -40 C F −40|temp 0 C K 273.15|temp 36.6 C F 97.88|temp 0 K C −273.15|temp 671.67 R F 212
        """
        val bad = rows.trim().split(Regex("[|\n]")).map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { r -> val (k, x, a, b, want) = r.split(" "); val got = c(k, x, a, b); if (got == want) null else "$r → $got" }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }
    /** 每一对单位换过去再换回来，要一模一样；符号和名称不能重复 */
    @Test fun roundTrip() {
        for (m in Units.all) {
            for (a in m.units) for (b in m.units) { val x = q("12.34"); val y = Units.convert(Units.convert(x, a, b), b, a); assertTrue("${m.id} ${a.id} ${b.id}", y.compareTo(x) == 0) }
            for (f in listOf<(U) -> String>({ it.id }, { it.zh }, { it.en }, { it.sym })) assertEquals(m.id, m.units.size, m.units.map(f).toSet().size)
            assertTrue(m.unit(m.a) != null && m.unit(m.b) != null)
        }
    }
    @Test fun numbers() {
        assertEquals("0", Fmt.num(q("0"))); assertEquals("1,234,567.5", Fmt.num(q("1234567.5"), true)); assertEquals("−1,234", Fmt.num(q("-1234"), true)); assertEquals("123456789012345", Fmt.num(q("123456789012345")))
        assertEquals("1.234567891×10¹⁵", Fmt.num(q("1234567891234567"))); assertEquals("0.3333333333", Fmt.num(q("1/3"))); assertEquals("0.000000001", Fmt.num(q("0.000000001"))); assertEquals("−2.5×10⁻¹⁰", Fmt.num(q("-0.00000000025"))); assertEquals("1", Fmt.num(q("0.99999999999")))
        assertEquals("12,345.68", Fmt.money(q("12345.675"), true)); assertEquals("1,000.", Fmt.typed("1000.", true)); assertEquals("100", Fmt.group("100", true))
    }
    @Test fun radix() {
        for (r in Radix.all) assertEquals("255", Radix.text(Radix.parse(Radix.text(java.math.BigInteger("255"), r), r), 10))
        assertEquals("1111 1111", Radix.show(Radix.text(java.math.BigInteger("255"), 2), 2, false)); assertEquals("FF", Radix.text(java.math.BigInteger("255"), 16)); assertEquals("377", Radix.text(java.math.BigInteger("255"), 8))
        assertEquals("FFFF FFFF FFFF FFFF", Radix.show(Radix.text(java.math.BigInteger("18446744073709551615"), 16), 16, false)); assertTrue(!Radix.ok('2', 2) && !Radix.ok('8', 8) && !Radix.ok('A', 10) && Radix.ok('F', 16)); assertEquals("0", Radix.text(Radix.parse("", 2), 2))
    }
    /** 期望值由 Python 的 datetime 算出 */
    @Test fun dates() {
        for (r in listOf("2016-03-18 16878 5", "1954-02-19 -5795 5", "2041-09-08 26183 0", "2133-08-06 59752 4", "1917-04-30 -19239 1", "1925-12-30 -16073 3", "2194-09-22 82079 1", "2092-04-22 44672 2", "1933-10-12 -13230 4", "2031-03-26 22364 3", "2109-02-21 50820 4", "1920-10-25 -17965 1", "2082-02-05 40943 4", "1977-01-17 2573 1", "1913-06-16 -20653 1", "1930-11-05 -14302 3", "2055-08-14 31271 6", "2050-01-24 29243 1", "1925-01-26 -16411 1", "1986-05-14 5977 3", "1932-07-21 -13678 4", "2097-09-30 46659 1", "2052-05-05 30075 0", "1921-03-19 -17820 6")) { val (a, n, w) = r.split(" "); val (y, m, d) = a.split("-").map { it.toInt() }; val x = Day(y, m, d); assertEquals(a, n.toLong(), x.n); assertEquals(a, w.toInt(), x.week); assertEquals(x, Day.of(x.n)); assertEquals(a, x.toString()) }
        var p = Day(1900, 1, 1).n; for (i in 0..109570) { val d = Day.of(p + i); assertEquals(p + i, d.n); assertTrue(d.d in 1..Day.len(d.y, d.m)) }
        assertEquals(2, Day(2026, 12, 22).week); assertEquals(29, Day.len(2000, 2)); assertEquals(28, Day.len(2100, 2))
        assertEquals(Triple(0, 1, 0), Day.span(Day(2026, 1, 31), Day(2026, 2, 28))); assertEquals(Triple(1, 0, 0), Day.span(Day(2024, 2, 29), Day(2025, 2, 28))); assertEquals(Triple(0, 1, 2), Day.span(Day(2026, 1, 31), Day(2026, 3, 2)))
        assertEquals(Triple(1, 11, 20), Day.span(Day(2025, 1, 2), Day(2026, 12, 22))); assertEquals(Triple(0, 0, 0), Day.span(Day(2026, 5, 5), Day(2026, 5, 5)))
    }
    @Test fun discountAndTax() {
        assertEquals(mapOf("折后价" to "80.00", "省下" to "20.00", "相当于" to "8 折"), outs("discount", 0, "100", "20")); assertEquals("8.8 折", outs("discount", 0, "59.90", "12")["相当于"]); assertEquals("52.71", outs("discount", 0, "59.90", "12")["折后价"])
        assertEquals(mapOf("折后价" to "50.00", "省下" to "0.00"), outs("discount", 0, "50", "0")); assertEquals("0.00", outs("discount", 0, "50", "100")["折后价"])
        assertEquals(mapOf("含税总额" to "108.00", "税额" to "8.00"), outs("tax", 0, "100", "8")); assertEquals(mapOf("税前金额" to "100.00", "税额" to "8.00"), outs("tax", 1, "108", "8")); assertEquals(mapOf("税前金额" to "92.59", "税额" to "7.41"), outs("tax", 1, "100", "8"))
        assertEquals("1,080,000.00", outs("tax", 0, "1000000", "8", sep = true)["含税总额"]); assertEquals("8", Tools.all["tax"]!![0].fields[1].def); assertEquals("100.00", outs("tax", 1, "100", "0")["税前金额"])
    }
    @Test fun bmi() {
        assertEquals(mapOf("BMI" to "22.5", "国际标准（WHO）" to "正常", "亚洲标准" to "正常"), outs("bmi", 0, "170", "65")); assertEquals(mapOf("BMI" to "24.0", "国际标准（WHO）" to "正常", "亚洲标准" to "超重"), outs("bmi", 0, "160", "61.5"))
        val b = { s: String -> java.math.BigDecimal(s) }; assertEquals("Underweight", Tools.bmiClass(b("18.4"), true).second); assertEquals("Normal", Tools.bmiClass(b("18.5"), false).second); assertEquals("Overweight", Tools.bmiClass(b("25.0"), false).second); assertEquals("Obese", Tools.bmiClass(b("30.0"), false).second); assertEquals("Overweight", Tools.bmiClass(b("27.4"), true).second); assertEquals("Obese", Tools.bmiClass(b("27.5"), true).second)
        assertEquals("—", outs("bmi", 0, "0", "65")["BMI"]); assertNull(Tools.bmi(q("170"), q("0")))
    }
    /** 期望值由 Python 的 decimal 算出 */
    @Test fun finance() {
        assertEquals(mapOf("每月还款" to "2387.08", "总利息" to "359347.53", "总还款" to "859347.53"), outs("finance", 1, "500000", "4", "30")); assertEquals("1000.00", outs("finance", 1, "12000", "0", "1")["每月还款"]); assertEquals("—", outs("finance", 1, "12000", "4", "0")["每月还款"])
        assertEquals(mapOf("到期总额" to "85899.70", "共存入" to "70000.00", "利息" to "15899.70"), outs("finance", 0, "10000", "500", "3.5", "10")); assertEquals("16000.00", outs("finance", 0, "10000", "500", "0", "1")["到期总额"]); assertEquals("10000.00", outs("finance", 0, "10000", "500", "5", "0")["到期总额"])
    }
    @Test fun typing() {
        fun t(keys: String, start: String = "0", neg: Boolean = false, max: Long = 1000, places: Int = 2): String { var s = start; var f = true; for (k in keys.split(" ")) { Typing.number(s, k, f, max, places, neg)?.let { s = it }; f = false }; return s }
        assertEquals("12.34", t("1 2 dot 3 4 5")); assertEquals("5", t("5", "1")); assertEquals("0.5", t("dot 5", "9")); assertEquals("0", t("00 0")); assertEquals("0.05", t("0 dot 0 5")); assertEquals("999", t("9 9 9 9")); assertEquals("-4", t("4 neg", neg = true)); assertEquals("4", t("4 neg")); assertEquals("-40", t("neg 4 0", neg = true)); assertEquals("0", t("4 del del", neg = true)); assertEquals("0", t("5 neg del", neg = true)); assertEquals("12", t("1 2 dot", places = 0)); assertEquals("100", t("1 00"))
        assertEquals(0, Typing.value("-0").n.signum()); assertEquals("1.5", Fmt.num(Typing.value("1.50"))); assertEquals("1", Fmt.num(Typing.value("1.")))
    }
}
