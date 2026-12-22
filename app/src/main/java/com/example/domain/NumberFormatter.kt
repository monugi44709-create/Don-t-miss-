package com.example.domain

import com.example.data.model.NumberFormatStyle
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object NumberFormatter {

    fun formatAmount(
        amount: Double,
        style: NumberFormatStyle = NumberFormatStyle.INTERNATIONAL,
        maxDecimals: Int = 2,
    ): String {
        if (amount.isNaN() || amount.isInfinite()) return "—"
        val effectiveDecimals = when {
            maxDecimals != 2 -> maxDecimals
            abs(amount) >= 100 -> 2
            abs(amount) >= 1 -> 2
            amount == 0.0 -> 2
            abs(amount) >= 0.01 -> 4
            else -> 6
        }
        val symbols = when (style) {
            NumberFormatStyle.EUROPEAN -> DecimalFormatSymbols(Locale.GERMANY).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            else -> DecimalFormatSymbols(Locale.US).apply {
                groupingSeparator = ','
                decimalSeparator = '.'
            }
        }
        if (style == NumberFormatStyle.INDIAN) {
            return formatIndianGrouping(amount, effectiveDecimals)
        }
        val pattern = buildString {
            append("#,##0")
            if (effectiveDecimals > 0) {
                append('.')
                repeat(minOf(2, effectiveDecimals)) { append('0') }
                repeat((effectiveDecimals - 2).coerceAtLeast(0)) { append('#') }
            }
        }
        return DecimalFormat(pattern, symbols).format(amount)
    }

    private fun formatIndianGrouping(amount: Double, decimals: Int): String {
        val negative = amount < 0
        val absVal = abs(amount)
        val formatted = String.format(Locale.US, "%.${decimals}f", absVal)
        val parts = formatted.split('.')
        val intPart = parts[0]
        val decPart = if (parts.size > 1) parts[1] else ""
        val groupedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val lastThree = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
            "$groupedRest,$lastThree"
        }
        val trimmedDec = if (decimals > 2) {
            val kept = decPart.take(2)
            val extra = decPart.drop(2).trimEnd('0')
            kept + extra
        } else decPart
        val sign = if (negative) "-" else ""
        return if (trimmedDec.isNotEmpty()) "$sign$groupedInt.$trimmedDec" else "$sign$groupedInt"
    }

    fun formatRate(rate: Double): String {
        if (rate.isNaN() || rate.isInfinite() || rate == 0.0) return "—"
        return when {
            rate >= 1000 -> String.format(Locale.US, "%.2f", rate)
            rate >= 100 -> String.format(Locale.US, "%.3f", rate)
            rate >= 1 -> String.format(Locale.US, "%.4f", rate)
            rate >= 0.01 -> String.format(Locale.US, "%.5f", rate)
            else -> String.format(Locale.US, "%.6f", rate)
        }
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Never"
        val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatShortDateTime(millis: Long): String {
        if (millis <= 0L) return ""
        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatPercentChange(pct: Double): String {
        val sign = if (pct > 0) "+" else ""
        return String.format(Locale.US, "%s%.2f%%", sign, pct)
    }

    fun formatRelativeTime(millis: Long): String {
        if (millis <= 0L) return "Not updated yet"
        val diffSec = ((System.currentTimeMillis() - millis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60 -> "Just now"
            diffSec < 3600 -> "${diffSec / 60}m ago"
            diffSec < 86400 -> "${diffSec / 3600}h ago"
            else -> "${diffSec / 86400}d ago"
        }
    }
}
