package io.github.anshi1014.miuicalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ToneTest {
    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    private fun hue(c: Int): Float { val r = (c shr 16 and 255) / 255f; val g = (c shr 8 and 255) / 255f; val b = (c and 255) / 255f; val hi = maxOf(r, g, b); val d = hi - minOf(r, g, b); return 60 * ((if (hi == r) (g - b) / d + 6 else if (hi == g) (b - r) / d + 2 else (r - g) / d + 4) % 6) }
    /** 每一种颜色在浅色和深色底上都要看得清 */
    @Test fun readable() { for (r in 0..255 step 17) for (g in 0..255 step 17) for (b in 0..255 step 17) { if (maxOf(r, g, b) - minOf(r, g, b) < 20) continue; val c = Tone.readable(r / 255f, g / 255f, b / 255f); val l = Tone.light(c); assertTrue("$r $g $b → ${Integer.toHexString(c)} $l", l in Tone.DARK - .01f..Tone.LIGHT + .02f) } }
    @Test fun picksTheMain() {
        val sea = IntArray(1000) { if (it % 10 < 6) rgb(60, 130, 190) else if (it % 10 < 9) rgb(230, 230, 228) else rgb(250, 180, 60) }; val h = hue(Tone.pick(sea)!!); assertTrue("$h", abs(h - 208) < 14)
        val leaf = IntArray(1000) { if (it % 10 < 5) rgb(50, 120, 60) else rgb(120, 116, 110) }; assertTrue(abs(hue(Tone.pick(leaf)!!) - 129) < 14)
        val rose = IntArray(1000) { if (it % 2 == 0) rgb(220, 60, 70) else rgb(225, 60, 50) }; val k = hue(Tone.pick(rose)!!); assertTrue("$k", k > 345 || k < 15)
    }
    @Test fun greyHasNone() { assertNull(Tone.pick(IntArray(0))); assertNull(Tone.pick(IntArray(100) { rgb(it * 2, it * 2, it * 2 + 3) })); assertNull(Tone.pick(IntArray(1000) { if (it == 5) rgb(255, 0, 0) else rgb(90, 90, 90) })) }
    @Test fun builtIn() { assertEquals(setOf("ocean", "mint", "violet", "sunset", "mono"), Tone.built.keys); for ((k, c) in Tone.built) assertTrue(k + Tone.light(c), Tone.light(c) in .12f.. .32f) }
}

class PressTest {
    /** 按下快、放手慢，两边都不弹过头 */
    @Test fun noBounce() {
        val s = Spring(0f); s.to(1f, Press.DOWN, Press.DAMP); var t = 0; while (s.v < .95f) { s.step(.008f); t++; assertTrue(s.v <= 1.002f) }; val a = t; s.snap(1f); s.to(0f, Press.UP, Press.DAMP); t = 0; while (s.v > .05f) { s.step(.008f); t++; assertTrue(s.v >= -.002f) }
        assertTrue("$a $t", a * 8 in 80..160 && t > a * 1.7f)
    }
    @Test fun size() { assertEquals(.928f, Press.tall(1f), .001f); assertEquals(1 - 3.15f / 80, Press.wide(80f, 1f), .001f); assertEquals(1f, Press.wide(80f, 0f), 0f) }
}
