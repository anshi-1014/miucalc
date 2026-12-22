package io.github.anshi1014.miuicalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class FrostTest {
    private fun r(c: Int) = c shr 16 and 255
    private val opaque = 0xFF shl 24

    @Test fun flatStaysFlat() { val c = opaque or 0x3482FF; for (s in listOf(.1f, 1f, 2.6f, 6f)) assertTrue(Frost.blur(IntArray(20 * 30) { c }, 20, 30, s).all { p -> listOf(0, 8, 16).all { abs((p shr it and 255) - (c shr it and 255)) <= 1 } && p ushr 24 == 255 }) }

    @Test fun edgeBecomesSoft() {
        val w = 40; val out = Frost.blur(IntArray(w * 10) { if (it % w < 20) opaque else opaque or 0xFFFFFF }, w, 10, 2.6f); val row = (0 until w).map { r(out[5 * w + it]) }
        assertEquals(0, row.first()); assertEquals(255, row.last()); assertTrue(row.zipWithNext().all { (a, b) -> b >= a && b - a < 50 }); assertTrue(abs(row[19] + row[20] - 255) <= 2)
    }

    @Test fun halfAverages() { val a = Frost.half(intArrayOf(opaque, opaque or 0xFFFFFF, opaque or 0xFFFFFF, opaque), 2, 2); assertEquals(1, a.size); assertEquals(128, r(a[0])) }

    /** 浅色玻璃上写黑字，深色玻璃上写白字，不管背景什么颜色都要看得清楚 */
    @Test fun textStaysReadable() {
        fun lin(v: Int) = (v / 255.0).let { if (it <= .03928) it / 12.92 else Math.pow((it + .055) / 1.055, 2.4) }
        fun lum(c: Int) = .2126 * lin(r(c)) + .7152 * lin(c shr 8 and 255) + .0722 * lin(c and 255)
        val all = IntArray(6 * 6 * 6) { opaque or (it / 36 * 51 shl 16) or (it / 6 % 6 * 51 shl 8) or (it % 6 * 51) }
        for (clear in 0..100 step 20) {
        val worst = listOf(Frost.thick(all, false, clear), Frost.thin(all, false, clear)).map { a -> a.minOf { (lum(it) + .05) / .05 } } + listOf(Frost.thick(all, true, clear), Frost.thin(all, true, clear)).map { a -> a.minOf { 1.05 / (lum(it) + .05) } }
        println("最差对比度 $worst"); // 卡片上有小字，要 4.5；按键上都是大字，3 就够（WCAG AA）
        assertTrue("$worst", worst[0] >= 4.5 && worst[2] >= 4.5 && worst[1] >= 3 && worst[3] >= 3)
        }
    }
}
