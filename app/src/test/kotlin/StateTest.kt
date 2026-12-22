package io.github.anshi1014.miuicalc

import org.junit.Assert.assertEquals
import org.junit.Test

class StateTest {
    private fun eggs(keys: String): List<Int> {
        val s = CalcState(); val out = ArrayList<Int>(); val k = keys.split(" "); k.forEachIndexed { i, x -> s.egg = { if (it) out += i + 1 }; s.press(x) }; return out
    }
    private val eq = " eq"
    @Test fun egg() {
        assertEquals(listOf(14), eggs("1 0 1 4" + eq.repeat(10))); assertEquals(emptyList<Int>(), eggs("1 0 1 4" + eq.repeat(9))); assertEquals(listOf(14, 24), eggs("1 0 1 4" + eq.repeat(25)))
        assertEquals(emptyList<Int>(), eggs("1 0 1 5" + eq.repeat(20))); assertEquals(emptyList<Int>(), eggs("1 0 1 4" + eq.repeat(6) + " deg" + eq.repeat(9))); assertEquals(emptyList<Int>(), eggs("1 0 1 4 add 0" + eq.repeat(12)))
    }
    @Test fun eggKeepsHistoryClean() { val s = CalcState(); "1 0 1 4".split(" ").forEach { s.press(it) }; repeat(12) { s.press("eq") }; assertEquals(1, s.past.size); assertEquals("1014", toText(s.form!!.c)) }
}
