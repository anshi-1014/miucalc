package io.github.anshi1014.miuicalc

import java.math.BigDecimal

/** 汇率：以 1 美元能换多少来记。只有各国法定货币，不收加密货币和贵金属 */
class Rates(val at: Long, val rate: Map<String, String>, val date: Map<String, String>, name: (String) -> Pair<String, String>) {
    val m: Measurement = Measurement("money", "MYR", "USD", CODES.filter { it in rate }.map { c -> val (zh, en) = name(c); U(c, zh, en, c, "1/" + rate[c]!!) })
    /** 两种货币里比较旧的那个日期 */
    fun day(a: String, b: String) = listOfNotNull(date[a], date[b]).minOrNull() ?: ""

    companion object {
        const val URL = "https://api.frankfurter.dev/v2/rates?base=USD"
        const val HOUR = 3600 * 1000L
        /** 常用的排前面，其余按字母 */
        val CODES = ("MYR SGD USD CNY TWD HKD EUR GBP JPY KRW THB IDR VND PHP AUD NZD CAD CHF INR BND MOP " +
            "AED AFN ALL AMD AOA ARS AWG AZN BAM BBD BDT BHD BIF BMD BOB BRL BSD BTN BWP BYN BZD CDF CLP COP CRC CUP CVE CZK DJF DKK DOP DZD EGP ERN ETB FJD FKP GEL GHS GIP GMD GNF GTQ GYD HNL HTG HUF ILS IQD IRR ISK JMD JOD KES KGS KHR KMF KPW KWD KYD KZT LAK LBP LKR LRD LSL LYD MAD MDL MGA MKD MMK MNT MRU MUR MVR MWK MXN MZN NAD NGN NIO NOK NPR OMR PAB PEN PGK PKR PLN PYG QAR RON RSD RUB RWF SAR SBD SCR SDG SEK SHP SLE SOS SRD SSP STN SYP SZL TJS TMT TND TOP TRY TTD TZS UAH UGX UYU UZS VES VUV WST XAF XCD XCG XOF XPF YER ZAR ZMW ZWG").split(" ")
        /** 数字不对的（零、负数、写坏了）整项丢掉；没有马币和美元就当作这份资料不能用 */
        fun of(at: Long, items: List<Triple<String, String, String>>, name: (String) -> Pair<String, String>): Rates? {
            val ok = items.filter { (c, r, _) -> c in CODES && try { BigDecimal(r).signum() > 0 } catch (_: NumberFormatException) { false } }.associateBy { it.first }.toMutableMap()
            if ("USD" !in ok) ok["USD"] = Triple("USD", "1", ok.values.maxOfOrNull { it.third } ?: "")
            return if ("MYR" !in ok) null else Rates(at, ok.mapValues { it.value.second }, ok.mapValues { it.value.third }, name)
        }
    }
}
