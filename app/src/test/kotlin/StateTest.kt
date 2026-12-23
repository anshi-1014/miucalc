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
    private fun run(keys: String) = CalcState().also { s -> keys.split(" ").forEach { when (it) { "undo" -> s.undo(); "redo" -> s.redo(); else -> s.press(it) } } }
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

class RedoTest {
    private fun run(keys: String) = CalcState().also { s -> keys.split(" ").forEach { when (it) { "undo" -> s.undo(); "redo" -> s.redo(); else -> s.press(it) } } }
    private fun text(keys: String) = toText(run(keys).ed.root.c)
    @Test fun redo() {
        assertEquals("1+23", text("1 add 2 3 undo undo redo redo")); assertEquals("1+2", text("1 add 2 3 undo undo redo")); assertEquals("1+23", text("1 add 2 3 undo redo redo redo")); assertEquals("", text("redo"))
        assertEquals("", text("1 add 2 ac undo redo")); assertEquals("1/23", text("1 frac 2 3 undo undo undo undo redo redo redo redo")); assertEquals("1+4", text("1 add 2 undo 4 redo")); assertEquals("1+2", text("1 add 2 undo undo redo undo redo redo"))
    }
    @Test fun only() { assertEquals(false, run("1").canRedo); assertEquals(true, run("1 undo").canRedo); assertEquals(false, run("1 undo 2").canRedo); assertEquals(false, run("1 undo redo").canRedo); assertEquals(true, run("1 undo redo").canUndo); assertEquals(true, run("1 undo left").canRedo) }
}

class HistoryTest {
    private fun run(vararg sums: String) = CalcState().also { s -> for (x in sums) { x.split(" ").forEach { s.press(it) }; s.press("eq") } }
    private fun CalcState.list() = shownPast.map { toText(it.c) }
    @Test fun pinsFirst() { val s = run("1 add 1", "2 add 2", "3 add 3"); assertEquals(listOf("3+3", "2+2", "1+1"), s.list()); s.pin(s.past[2].id); assertEquals(listOf("1+1", "3+3", "2+2"), s.list()); s.pin(s.past[2].id); assertEquals(listOf("3+3", "2+2", "1+1"), s.list()) }
    @Test fun deletesAndRestores() {
        val s = run("1 add 1", "2 add 2", "3 add 3"); s.remove(s.past[1].id); assertEquals(listOf("3+3", "1+1"), s.list()); assertEquals(1, s.gone); s.remove(s.past[0].id); assertEquals(2, s.gone); s.restore(); assertEquals(listOf("3+3", "2+2", "1+1"), s.list()); assertEquals(0, s.gone)
        s.remove(s.past[0].id); s.forget(); s.restore(); assertEquals(listOf("2+2", "1+1"), s.list())
    }
    @Test fun clearKeepsPinned() { val s = run("1 add 1", "2 add 2", "3 add 3"); s.pin(s.past[1].id); s.clearPast(); assertEquals(listOf("2+2"), s.list()); assertEquals(2, s.gone); s.restore(); assertEquals(listOf("2+2", "3+3", "1+1"), s.list()) }
    /** 删掉刚算的那条以后再切换分数和小数，不能改到别条 */
    @Test fun switchingFormAfterDelete() { val s = run("1 add 1", "1 div 4"); val old = toText(s.past[1].r); s.remove(s.past[0].id); s.press("sd"); assertEquals(old, toText(s.past[0].r)); assertEquals(1, s.past.size) }
    @Test fun switchingKeepsPin() { val s = run("1 div 4"); s.pin(s.past[0].id); val a = toText(s.past[0].r); s.press("sd"); assertEquals(true, s.past[0].pin); assertEquals(false, a == toText(s.past[0].r)) }
    @Test fun limit() { val s = run("1 add 1"); s.pin(s.past[0].id); repeat(120) { s.press("1"); s.press("add"); s.press("2"); s.press("eq") }; assertEquals(100, s.past.size); assertEquals("1+1", s.list()[0]) }
}

class CashTest {
    private fun state() = CalcState().conv.apply { tool = "money"; rates = Rates.of(5, listOf("MYR" to "4", "SGD" to "1.25", "CNY" to "8", "EUR" to "0.8", "JPY" to "160").map { Triple(it.first, it.second, "2026-12-22") }) { it to it } }
    private fun ConvState.all() = measure()!!.let { m -> cashNow(m).indices.joinToString(" ") { units(m, it).id + "=" + shown(m, it) } }
    @Test fun showsAll() { val c = state(); "100".forEach { c.press("$it") }; assertEquals("MYR=100 SGD=31.25 USD=25.00 CNY=200.00", c.all()) }
    @Test fun nextUsesNextRow() { val c = state(); "100".forEach { c.press("$it") }; c.press("next"); assertEquals(1, c.act()); "10".forEach { c.press("$it") }; assertEquals("MYR=32.00 SGD=10 USD=8.00 CNY=64.00", c.all()); repeat(3) { c.press("next") }; assertEquals(0, c.act()) }
    @Test fun ticking() {
        val c = state(); val m = c.measure()!!; "100".forEach { c.press("$it") }; c.toggleCash(m, "EUR"); assertEquals("MYR=100 SGD=31.25 USD=25.00 CNY=200.00 EUR=20.00", c.all())
        c.toggleCash(m, "MYR"); assertEquals("SGD=31.25 USD=25.00 CNY=200.00 EUR=20.00", c.all()); assertEquals(0, c.act()); c.choose(m, 2); c.toggleCash(m, "SGD"); assertEquals(1, c.act()); assertEquals("USD=25.00 CNY=200.00 EUR=20.00", c.all())
        c.toggleCash(m, "EUR"); c.toggleCash(m, "USD"); assertEquals("USD=25.00 CNY=200.00", c.all())
    }
    @Test fun missingCurrency() { val c = state(); c.cash.clear(); c.cash.addAll(listOf("THB", "SGD")); assertEquals(listOf("SGD", "MYR"), c.cashNow(c.measure()!!)) }
}
