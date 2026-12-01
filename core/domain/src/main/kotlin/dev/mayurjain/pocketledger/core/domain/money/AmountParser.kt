package dev.mayurjain.pocketledger.core.domain.money

import java.math.BigDecimal
import java.math.RoundingMode

/** Turns what the user typed into minor units, or explains why it can't. */
object AmountParser {

    sealed interface Result {
        data class Valid(val amountMinor: Long) : Result
        data object Empty : Result
        data object NotANumber : Result
        data object NotPositive : Result
        data object TooManyDecimals : Result
        data object TooLarge : Result
    }

    /** 10 crore / 100 million in major units: a sane ceiling for a personal ledger. */
    const val MAX_MINOR: Long = 100_000_000_00L

    fun parse(input: String): Result {
        val cleaned = input.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return Result.Empty
        if (!cleaned.matches(Regex("""\d*\.?\d*""")) || cleaned == ".") return Result.NotANumber
        val value = BigDecimal(cleaned)
        if (value.scale() > 2) return Result.TooManyDecimals
        val minor = value.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2)
        if (minor.signum() <= 0) return Result.NotPositive
        if (minor > BigDecimal.valueOf(MAX_MINOR)) return Result.TooLarge
        return Result.Valid(minor.longValueExact())
    }

    /** `12345` -> `"123.45"`, `1200` -> `"12"`: what to put back in a text field when editing. */
    fun toInput(amountMinor: Long): String =
        BigDecimal.valueOf(amountMinor, 2).stripTrailingZeros().toPlainString()
}
