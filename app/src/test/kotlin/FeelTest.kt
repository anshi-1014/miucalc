package io.github.anshi1014.miuicalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class FeelTest {
    private val span = 126f
    private fun drag(p: Float, l: Float = 0f) = PadDrag().apply { begin(p, l, 0f, span) }

    /** 收起时往下拉：整块往下移，越拉越重，按键不变形 */
    @Test fun resistsWhenShut() {
        val d = drag(0f); var last = 0f; var step = 99f
        for (y in 10..300 step 10) { d.move(y.toFloat()); assertEquals(0f, d.p, 0f); assertTrue(d.lift > last); assertTrue(d.lift - last < step); step = d.lift - last; last = d.lift }
        assertTrue(last < 90f); d.move(0f); assertEquals(0f, d.lift, .01f); d.move(-63f); assertEquals(.5f, d.p, .01f); assertEquals(0f, d.lift, .01f)
        for (x in listOf(-90f, -10f, 0f, 5f, 100f)) assertEquals(x, PadDrag.rub(PadDrag.unrub(x)), .01f)
    }
    /** 展开后往下拉：手指走多少就收多少，不会另外往下移 */
    @Test fun followsWhenOpen() {
        val d = drag(1f); for (y in 0..126) { d.move(y.toFloat()); assertEquals(1 - y / span, d.p, .001f); assertEquals(0f, d.lift, 0f) }
        d.move(63f); assertEquals(.5f, d.p, .001f); d.move(-126f); assertEquals(1.25f, d.p, .001f)
    }
    /** 动画走到一半、冲过头或正在弹回时按住，都不能跳一下 */
    @Test fun catchesMidway() {
        for (p in listOf(-.08f, -.01f, 0f, .02f, .029f, .031f, .1f, .5f, .97f, 1f, 1.06f)) for (l in listOf(0f, 3f, 30f, 60f)) for (s in listOf(-1, 1)) {
            val d = drag(p, l); var a = p; var b = l
            for (y in 1..200) { d.move(s * y.toFloat()); assertTrue("p=$p l=$l y=${s * y}: $a → ${d.p}", abs(d.p - a) < .02f); assertTrue("l=$l $b → ${d.lift}", abs(d.lift - b) < 2.2f); a = d.p; b = d.lift }
        }
    }
    @Test fun decides() {
        fun go(p: Float, y: Float, v: Float = 0f) = drag(p).run { move(y); opens(v) }
        assertTrue(go(1f, 40f)); assertFalse(go(1f, 80f)); assertFalse(go(1f, 20f, 700f)); assertFalse(go(0f, 200f)); assertFalse(go(0f, 100f, -900f)); assertFalse(go(0f, -40f)); assertTrue(go(0f, -80f)); assertTrue(go(0f, -30f, -600f)); assertTrue(go(1f, -50f))
        assertEquals(-2f, drag(1f).run { move(30f); speed(252f) }, .001f)
    }
    @Test fun arrange() {
        val all = listOf("a", "b", "c", "d"); assertEquals(all to emptyList<String>(), Arrange.fix(all, listOf(""), listOf("")))
        assertEquals(listOf("c", "a", "d") to listOf("b"), Arrange.fix(all, listOf("c", "a", "c", "x"), listOf("b", "b", "y"))); assertEquals(all to emptyList<String>(), Arrange.fix(all, emptyList(), all))
    }
}

class ThumbTest {
    private val e = 1e-4f
    @org.junit.Test fun grabsWhereItIs() { val d = ThumbDrag(3); d.begin(0f, .2f); org.junit.Assert.assertEquals(0f, d.move(.2f), e); org.junit.Assert.assertEquals(1f, d.move(1.2f), e); org.junit.Assert.assertEquals(.5f, d.move(.7f), e) }
    @org.junit.Test fun catchesUp() { val d = ThumbDrag(3); d.begin(0f, 2.5f); org.junit.Assert.assertEquals(0f, d.move(2.5f), e); org.junit.Assert.assertEquals(1.6f, d.move(2.1f), e); org.junit.Assert.assertEquals(2f, d.move(2.6f).let { d.move(2.5f) }, e) }
    @org.junit.Test fun staysInside() { val d = ThumbDrag(2); d.begin(0f, .5f); org.junit.Assert.assertEquals(0f, d.move(-3f), e); org.junit.Assert.assertEquals(1f, d.move(9f), e) }
    @org.junit.Test fun lands() { val d = ThumbDrag(3); org.junit.Assert.assertEquals(1, d.land(.6f, 0f)); org.junit.Assert.assertEquals(0, d.land(.4f, 0f)); org.junit.Assert.assertEquals(1, d.land(.4f, 5f)); org.junit.Assert.assertEquals(0, d.land(.6f, -5f)); org.junit.Assert.assertEquals(2, d.land(2f, 50f)); org.junit.Assert.assertEquals(1, d.land(1f, 0f)) }
}
