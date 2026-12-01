package com.wangzan101.mika.core.safety.gate

import java.math.BigDecimal

/** Values on a checkout screen carry the currency displayed beside them. */
internal object ScreenMoney {
    data class Amount(val value: BigDecimal, val currency: String?)

    private const val SPACE = "[\\s\\p{Zs}]"
    private const val NUMBER = "[0-9][0-9.,]*(?:$SPACE+[0-9][0-9.,]*)*"
    private const val UNIT = "(?:NT[\$＄]|[¥￥\$＄€]|(?<![a-z])(?:PLN|EUR|CNY|USD|TWD|zł)(?![a-z])|元)"
    private val money = Regex("(?<![0-9.,])(?:(?<prefix>$UNIT)$SPACE*(?<prefixed>$NUMBER)|(?<suffixed>$NUMBER)$SPACE*(?<suffix>$UNIT))", RegexOption.IGNORE_CASE)
    private val plain = Regex("[0-9]+(?:\\.[0-9]{1,2})?")
    private val spaces = Regex(SPACE)
    private val localized = Regex("(?:[0-9]+|[0-9]{1,3}(?: [0-9]{3})+|[0-9]{1,3}(?:\\.[0-9]{3})+)(?:,[0-9]{1,2})?")
    private val machine = Regex("(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:\\.[0-9]{1,2})?")
    private val discounts = listOf("优惠", "减", "抵扣", "运费", "券", "红包", "已省", "rabat", "zniżka", "oszczędzasz", "dostawa", "wysyłka")

    fun isShown(text: String): Boolean = money.containsMatchIn(text)

    fun declared(text: String): Amount? {
        val clean = text.trim()
        val match = money.matchEntire(clean)
        if (match != null) return amount(match)
        return clean.takeIf(plain::matches)?.toBigDecimalOrNull()?.let { Amount(it, null) }
    }

    fun shown(text: String): List<Amount> = money.findAll(text).mapNotNull { match ->
        val before = text.substring(0, match.range.first).trimEnd()
        val after = text.substring(match.range.last + 1).trimStart()
        val left = before.lowercase()
        if (before.endsWith('-') || before.endsWith('−') || after.firstOrNull() in listOf('-', '–', '−') ||
            discounts.any { left.takeLast(18).substringAfterLast(':').trim().endsWith(it) || left.takeLast(18).trimEnd(':').trimEnd().endsWith(it) }
        ) null else amount(match)
    }.toList()

    private fun amount(match: MatchResult): Amount? {
        val unit = (match.groups["prefix"] ?: match.groups["suffix"])?.value?.uppercase()
        val currency = when (unit) {
            "ZŁ", "PLN" -> "PLN"
            "€", "EUR" -> "EUR"
            "¥", "￥", "元", "CNY" -> "CNY"
            "NT$", "NT＄", "TWD" -> "TWD"
            "$", "＄", "USD" -> "USD"
            else -> return null
        }
        val digits = (match.groups["prefixed"] ?: match.groups["suffixed"])?.value?.let { spaces.replace(it, " ") } ?: return null
        val canonical = when {
            currency in setOf("PLN", "EUR") && localized.matches(digits) -> digits.replace(" ", "").replace(".", "").replace(',', '.')
            currency in setOf("PLN", "EUR") && plain.matches(digits) -> digits
            currency !in setOf("PLN", "EUR") && machine.matches(digits) -> digits.replace(",", "")
            else -> return null
        }
        return canonical.toBigDecimalOrNull()?.let { Amount(it, currency) }
    }
}
