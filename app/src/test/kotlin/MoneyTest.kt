package io.github.anshi1014.miuicalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {
    private val raw = listOf(Triple("MYR", "4.1858", "2026-12-22"), Triple("SGD", "1.3011", "2026-12-21"), Triple("VND", "26092", "2026-12-22"), Triple("KWD", "0.30712", "2026-12-22"), Triple("BTC", "1.0E-5", "2026-12-20"), Triple("EUR", "0", "2026-12-22"), Triple("JPY", "abc", "2026-12-22"))
    private val r = Rates.of(5, raw) { it to it }!!
    private fun conv(x: String, a: String, b: String) = Fmt.cash(Units.convert(q(x), r.m.unit(a)!!, r.m.unit(b)!!))

    @Test fun converts() {
        assertEquals("418.58", conv("100", "USD", "MYR")); assertEquals("0.2389", conv("1", "MYR", "USD")); assertEquals("23.89", conv("100", "MYR", "USD"))
        assertEquals("310.84", conv("1000", "MYR", "SGD")); assertEquals("623345.60", conv("100", "MYR", "VND")); assertEquals("0.007337", conv("100", "VND", "KWD").let { conv("623.3", "VND", "KWD") }); assertEquals("7.00", conv("7", "MYR", "MYR"))
    }
    @Test fun keepsOnlyGoodCurrencies() {
        assertEquals(listOf("MYR", "SGD", "USD", "VND", "KWD"), r.m.units.map { it.id }); assertEquals("2026-12-21", r.day("MYR", "SGD")); assertEquals("2026-12-22", r.day("MYR", "USD"))
        assertNull(Rates.of(5, raw.drop(1)) { it to it }); assertNull(Rates.of(5, emptyList()) { it to it }); assertEquals(Rates.CODES.size, Rates.CODES.toSet().size); assertTrue(Rates.CODES.all { it.length == 3 })
    }
    @Test fun cash() { assertEquals("0", Fmt.cash(q("0"))); assertEquals("1,234,567.89", Fmt.cash(q("1234567.891"), true)); assertEquals("0.00003833", Fmt.cash(q("0.0000383259"))); assertEquals("0.238903", Fmt.sig(q("1/4.1858"), 6)); assertEquals("26092", Fmt.sig(q("26092"), 6)) }
}
