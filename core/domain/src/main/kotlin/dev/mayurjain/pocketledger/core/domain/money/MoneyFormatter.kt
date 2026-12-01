package dev.mayurjain.pocketledger.core.domain.money

import dev.mayurjain.pocketledger.core.model.AppCurrency
import kotlin.math.abs

/**
 * Formats minor-unit amounts for display.
 *
 * INR uses Indian lakh/crore grouping (12,34,567), the others use groups of three
 * (1,234,567). Done by hand so output is identical on every device and JVM.
 */
object MoneyFormatter {

    private const val MINUS = "−"

    /** `123456789` INR -> `₹12,34,567.89`; USD -> `$1,234,567.89`. */
    fun format(amountMinor: Long, currency: AppCurrency, showSign: Boolean = false): String {
        val units = abs(amountMinor)
        val fraction = (units % 100).toString().padStart(2, '0')
        return sign(amountMinor, showSign) + currency.symbol + group(units / 100, currency) + "." + fraction
    }

    /** Whole units without decimals, for headline numbers: `₹1,250`. */
    fun formatWhole(amountMinor: Long, currency: AppCurrency, showSign: Boolean = false): String =
        sign(amountMinor, showSign) + currency.symbol + group(abs(amountMinor) / 100, currency)

    /** Short axis labels: `₹950`, `₹12K`, `₹1.2M`. */
    fun formatCompact(amountMinor: Long, currency: AppCurrency): String {
        val units = abs(amountMinor) / 100.0
        val text = when {
            units >= 1_000_000 -> trim(units / 1_000_000) + "M"
            units >= 1_000 -> trim(units / 1_000) + "K"
            else -> units.toLong().toString()
        }
        return sign(amountMinor, false) + currency.symbol + text
    }

    private fun sign(amountMinor: Long, showPlus: Boolean) = when {
        amountMinor < 0 -> MINUS
        showPlus && amountMinor > 0 -> "+"
        else -> ""
    }

    private fun trim(value: Double): String {
        val rounded = Math.round(value * 10) / 10.0
        return if (rounded >= 10 || rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
    }

    internal fun group(whole: Long, currency: AppCurrency): String {
        val digits = whole.toString()
        if (digits.length <= 3) return digits
        val head = digits.dropLast(3)
        val tail = digits.takeLast(3)
        val size = if (currency == AppCurrency.INR) 2 else 3
        return head.reversed().chunked(size).joinToString(",").reversed() + "," + tail
    }
}
