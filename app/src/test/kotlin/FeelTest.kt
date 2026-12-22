package io.github.anshi1014.miuicalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class FeelTest {
    private val span = 126f
    /** 键盘上沿的位置，往下为正 */
    private fun top(d: PadDrag) = -d.p * span + d.lift

    /** 不管从哪里开始、怎么来回拖，键盘都不能和手指反着走 */
    @Test fun followsFinger() {
        val r = Random(5)
        repeat(400) {
            val d = PadDrag(); var y = 0f; d.begin(listOf(0f, 1f, r.nextFloat())[it % 3], if (it % 2 == 0) 0f else r.nextFloat() * 80 - 40, y); var last = top(d)
            repeat(120) { val dy = r.nextFloat() * 30 - 15; y += dy; d.move(y, span); val t = top(d); assertTrue("dy=$dy, $last → $t", if (dy > 0) t >= last - .02f else t <= last + .02f); assertTrue(d.p in 0f..1f); last = t }
        }
    }
    @Test fun resists() {
        val d = PadDrag(); d.begin(0f, 0f, 0f); d.move(100f, span); assertEquals(0f, d.p, 0f); assertTrue(d.lift in 30f..60f); d.move(200f, span); assertTrue(d.lift < 90f)
        d.move(0f, span); assertEquals(0f, d.lift, .01f); d.move(-63f, span); assertEquals(.5f, d.p, .01f); assertEquals(0f, d.lift, .01f); d.move(-226f, span); assertEquals(1f, d.p, 0f); assertTrue(d.lift < -30f)
        for (x in listOf(-90f, -10f, 0f, 5f, 100f)) assertEquals(x, PadDrag.rub(PadDrag.unrub(x)), .01f)
    }
    @Test fun decides() {
        fun go(p: Float, y: Float, v: Float = 0f) = PadDrag().run { begin(p, 0f, 0f); move(y, span); opens(v, span) }
        assertTrue(go(1f, 40f)); assertFalse(go(1f, 90f)); assertFalse(go(0f, 200f)); assertFalse(go(0f, -40f)); assertTrue(go(0f, -80f)); assertTrue(go(0f, -30f, -600f)); assertFalse(go(1f, 20f, 900f)); assertTrue(go(1f, -50f))
    }
    @Test fun arrange() {
        val all = listOf("a", "b", "c", "d"); assertEquals(all to emptyList<String>(), Arrange.fix(all, listOf(""), listOf("")))
        assertEquals(listOf("c", "a", "d") to listOf("b"), Arrange.fix(all, listOf("c", "a", "c", "x"), listOf("b", "b", "y"))); assertEquals(all to emptyList<String>(), Arrange.fix(all, emptyList(), all))
    }
}
