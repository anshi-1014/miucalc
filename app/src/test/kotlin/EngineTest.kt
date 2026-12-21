package io.github.anshi1014.miuicalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 写法：F(a|b) 分数, M(w|a|b) 带分数, ^(x) 次方, R(x) 根号, N(n|x) n 次根, A(x) 绝对值, L(b|x) 对数, S(x) ×10^ */
class EngineTest {
    private val key = mapOf('F' to T.FRAC, 'M' to T.MIXED, '^' to T.POW, 'R' to T.SQRT, 'N' to T.ROOT, 'A' to T.ABS, 'L' to T.LOGB, 'S' to T.SCI)
    private val fn = Regex("^(asin|acos|atan|sin|cos|tan|ln|log)\\(")
    private fun parse(s: String): Row {
        var i = 0
        fun row(stop: String): List<Node> {
            val c = ArrayList<Node>()
            while (i < s.length && s[i] !in stop) {
                val f = fn.find(s.substring(i))
                if (f != null) { c += Node(T.FN, f.groupValues[1]); i += f.value.length; c += row(")"); if (i < s.length) { c += ch(")"); i++ }; continue }
                val k = key[s[i]]
                if (k != null && i + 1 < s.length && s[i + 1] == '(') { i += 2; val sl = arrayListOf(row("|)")); while (s[i] == '|') { i++; sl += row("|)") }; i++; c += Node(k, "", sl); continue }
                if (s[i] == '(') { c += ch("("); i++; c += row(")"); if (i < s.length) { c += ch(")"); i++ }; continue }
                c += ch(when (s[i]) { '-' -> "−"; '*' -> "×"; '/' -> "÷"; else -> s[i].toString() }); i++
            }
            return c
        }
        return rowOf(row(""))
    }
    private val bad = ArrayList<String>()
    private fun t(src: String, want: String, deg: Boolean = true, pct: Boolean = false, fix: Int = -1, sep: Boolean = false) {
        val got = try { Engine.forms(Engine.evaluate(parse(src), Engine.Ctx(deg = deg, dailyPct = pct)), fix, sep).joinToString(" ; ") { toText(it.c) } } catch (e: CalcError) { "!" }
        if (got != want) bad += "$src → $got，应为 $want"
    }

    @Test fun answers() {
        t("1+2*3", "7")
        t("0.1+0.2", "3/10 ; 0.3")
        t("F(1|3)+F(1|6)", "1/2 ; 0.5")
        t("F(7|3)", "7/3 ; 2 1/3 ; 2.33333333333")
        t("-F(7|3)", "−7/3 ; −2 1/3 ; −2.33333333333")
        t("M(2|1|2)*2", "5")
        t("F(1|F(1|2))", "2")
        t("F(1+F(1|2)|3)", "1/2 ; 0.5")
        t("R(8)", "2√2 ; 2.82842712475")
        t("R(F(1|2))", "(√2)/2 ; 0.707106781187")
        t("R(2)*R(2)", "2")
        t("F(1|1+R(2))", "√2−1 ; 0.414213562373")
        t("-2^(2)", "−4")
        t("(-2)^(2)", "4")
        t("2^(10)", "1024")
        t("2^(-2)", "1/4 ; 0.25")
        t("8^(F(1|3))", "2")
        t("2^(0.5)", "√2 ; 1.41421356237")
        t("N(3|27)", "3")
        t("N(3|0-8)", "−2")
        t("N(4|16)", "2")
        t("N(3|2)", "1.25992104989")
        t("2^(3)^(2)", "64")
        t("2^(3^(2))", "512")
        t("sin(30)", "1/2 ; 0.5")
        t("cos(45)", "(√2)/2 ; 0.707106781187")
        t("tan(60)", "√3 ; 1.73205080757")
        t("tan(90)", "!")
        t("sin(180)", "0")
        t("cos(15)", "(√6+√2)/4 ; 0.965925826289")
        t("sin(F(π|6))", "1/2 ; 0.5", deg = false)
        t("cos(π)", "−1", deg = false)
        t("tan(F(π|4))", "1", deg = false)
        t("sin(1)", "0.841470984808", deg = false)
        t("sin(37)", "0.601815023152")
        t("asin(0.5)", "30")
        t("acos(0)", "90")
        t("atan(1)", "π/4 ; 0.785398163397", deg = false)
        t("asin(2)", "!")
        t("acos(F(1|3))", "70.5287793655")
        t("sin(20+10)^(2)", "1/4 ; 0.25")
        t("sin(30", "1/2 ; 0.5")
        t("2sin(30)", "1")
        t("2π", "2π ; 6.28318530718")
        t("1/2π", "0.159154943092")
        t("π^(2)", "π^2 ; 9.86960440109")
        t("log(1000)", "3")
        t("log(0.01)", "−2")
        t("ln(e)", "1")
        t("ln(e^(3))", "3")
        t("ln(2)", "0.69314718056")
        t("L(2|8)", "3")
        t("L(4|8)", "3/2 ; 1 1/2 ; 1.5")
        t("ln(0)", "!")
        t("log(2)", "0.301029995664")
        t("5!", "120")
        t("0!", "1")
        t("3!!", "720")
        t("10C3", "120")
        t("10P3", "720")
        t("(0-1)!", "!")
        t("200!", "!")
        t("20!", "2.43290200818×10^18")
        t("15!", "1307674368000")
        t("50%", "1/2 ; 0.5")
        t("200+10%", "2001/10 ; 200 1/10 ; 200.1")
        t("200+10%", "220", pct = true)
        t("200-10%", "180", pct = true)
        t("200*10%", "20", pct = true)
        t("1/0", "!")
        t("F(1|0)", "!")
        t("F(1|)", "!")
        t("1+", "!")
        t("*2", "!")
        t("1..2", "!")
        t("^(2)", "!")
        t("2)", "!")
        t("", "!")
        t("R(0-1)", "!")
        t("0^(0)", "!")
        t("2S(3)", "2000")
        t("1/2S(3)", "1/2000 ; 0.0005")
        t("6.02S(23)", "6.02×10^23")
        t("1.5S(-9)", "3/2000000000 ; 1.5×10^(−9)")
        t("A(3-5)", "2")
        t("1/3", "1/3 ; 0.33", fix = 2)
        t("2/3*1", "2/3 ; 0.67", fix = 2)
        t("1234567.891", "1,234,567.891", sep = true)
        t("0.999999999999999", "1")
        t("99999999999999*10", "999999999999990")
        t("2(3+4)", "14")
        t("(2)(3)", "6")
        t("2F(1|2)", "1")
        t("8/2(2+2)", "1")
        t("e", "2.71828182846")
        t("R(12)+R(27)", "5√3 ; 8.66025403784")
        t("R(16.81)", "41/10 ; 4 1/10 ; 4.1")
        t("1.005*100", "201/2 ; 100 1/2 ; 100.5")
        t("cos(1)^(2)+sin(1)^(2)", "1", deg = false)
        t("2^(200)", "1.60693804426×10^60")
        t("9^(999)", "!")
        assertEquals("", bad.joinToString("\n"))
    }

    @Test fun packRoundTrip() {
        for (s in listOf("F(7|3)", "R(8)", "2π", "ln(2)", "0", "F(1|1+R(2))")) { val v = Engine.evaluate(parse(s)); val w = Engine.unpack(Engine.pack(v)); assertEquals(toText(Engine.forms(v)[0].c), toText(Engine.forms(w)[0].c)) }
    }

    /** 随机乱按：光标一直有效，排版没有坏数字 */
    @Test fun fuzzEditorAndLayout() {
        val r = Random(7); val ed = Editor(); val m = Measure { it.length * .55f }; val structs = T.entries.filter { it.slots > 0 && it != T.POW && it != T.SCI }
        repeat(20000) {
            when (r.nextInt(12)) { 0, 1, 2 -> ed.type("0123456789.+−×÷()!%πeCP"[r.nextInt(23)].toString()); 3 -> ed.struct(structs[r.nextInt(structs.size)]); 4 -> ed.power(if (r.nextBoolean()) "2" else ""); 5 -> ed.ins(Node(T.FN, "asin")); 6, 7, 8 -> ed.back(); 9 -> ed.left(); 10 -> ed.right(); 11 -> if (r.nextInt(9) == 0) ed.reset() else ed.out() }
            assertTrue(ed.i in 0..ed.row.c.size); var w = ed.row; while (w.up != null) w = w.up!!.at!!; assertTrue(w === ed.root)
            try { Engine.forms(Engine.evaluate(ed.root)) } catch (_: CalcError) {}
            if (it % 10 == 0) { val b = lay(ed.root, 40f, m); assertTrue(b.items.all { i -> (i.x + i.y + i.w + i.h).isFinite() }); assertEquals(1, b.carets.count { c -> c.row === ed.row && c.i == ed.i }) }
        }
    }
}
