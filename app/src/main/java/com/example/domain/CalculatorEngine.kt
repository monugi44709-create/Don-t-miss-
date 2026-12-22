package com.example.domain

import java.util.Locale
import kotlin.math.abs

object CalculatorEngine {

    /**
     * Evaluates basic arithmetic expressions with +, -, ×, ÷, *, /, and %.
     * Uses a simple recursive descent parser for safe precedence handling (×/÷ before +/-).
     */
    fun evaluate(rawExpression: String): Double? {
        val cleaned = rawExpression
            .replace("×", "*")
            .replace("÷", "/")
            .replace(",", "")
            .replace("\\s+".toRegex(), "")
        if (cleaned.isEmpty()) return null
        return try {
            val parser = Parser(cleaned)
            val result = parser.parseExpression()
            if (parser.pos != cleaned.length || result.isNaN() || result.isInfinite()) {
                null
            } else {
                result
            }
        } catch (_: Exception) {
            null
        }
    }

    private class Parser(private val s: String) {
        var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> {
                        pos++
                        x += parseTerm()
                    }
                    '-' -> {
                        pos++
                        x -= parseTerm()
                    }
                    else -> return x
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> {
                        pos++
                        x *= parseFactor()
                    }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        x /= divisor
                    }
                    else -> return x
                }
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -parseFactor()
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
                pos++
            }
            if (start == pos) throw IllegalArgumentException("Expected number at $pos")
            var value = s.substring(start, pos).toDouble()
            if (pos < s.length && s[pos] == '%') {
                pos++
                value /= 100.0
            }
            return value
        }
    }

    fun formatCalculatorResult(value: Double): String {
        val rounded = if (abs(value - value.toLong()) < 1e-9 && abs(value) < 1e15) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        }
        return rounded.ifEmpty { "0" }
    }
}
