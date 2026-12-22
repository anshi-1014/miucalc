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

class UndoTest {
    private fun run(keys: String) = CalcState().also { s -> keys.split(" ").forEach { if (it == "undo") s.undo() else s.press(it) } }
    private fun text(keys: String) = toText(run(keys).ed.root.c)
    @Test fun undo() {
        assertEquals("1+2", text("1 add 2 3 undo")); assertEquals("1+", text("1 add 2 3 undo undo")); assertEquals("", text("1 undo")); assertEquals("", text("1 undo undo undo"))
        assertEquals("1+2", text("1 add 2 ac undo")); assertEquals("12", text("1 2 del undo")); assertEquals("1+2", text("1 add 2 eq 5 undo")); assertEquals("1/2", text("1 frac 2 3 undo")); assertEquals("1", text("1 frac undo"))
        assertEquals("5+3", text("5 frac undo add 3")); assertEquals("1/29", text("1 frac 2 3 undo 9")); assertEquals("1/2", text("1 frac 2 right left del undo".replace("right left ", "")))
    }
    @Test fun only() {
        assertEquals(false, CalcState().canUndo); assertEquals(false, run("ac").canUndo); assertEquals(false, run("deg shift shift left eq").canUndo); assertEquals(true, run("1").canUndo); assertEquals(false, run("1 undo").canUndo)
        val s = run("1 add 2 eq"); s.load(chars("9×9")); assertEquals("9×9", toText(s.ed.root.c)); s.undo(); assertEquals("1+2", toText(s.ed.root.c)); assertEquals("3", toText(s.form!!.c)); assertEquals("1+2", toText(s.past[0].c))
    }
    /** 还原的是同一批项，画面才不会整行重来 */
    @Test fun sameNodes() { val s = run("1 add 2"); val ids = s.ed.root.c.map { it.id }; s.press("ac"); s.undo(); assertEquals(ids, s.ed.root.c.map { it.id }) }
}
