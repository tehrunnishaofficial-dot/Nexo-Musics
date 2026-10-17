package com.example.duo.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object MathEvaluator {

    /**
     * Evaluates a mathematical expression string using a recursive descent parser.
     * Throws an exception if the expression is invalid or incomplete.
     */
    fun evaluate(raw: String): Double {
        val s = raw.replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(" ", "")

        if (s.isEmpty()) throw IllegalArgumentException("Empty expression")

        return ExpressionParser(s).parse()
    }

    private class ExpressionParser(private val s: String) {
        private var index = 0

        fun parse(): Double {
            val out = exprP()
            if (index < s.length) throw IllegalArgumentException("Unexpected trailing tokens")
            if (!out.isFinite()) throw ArithmeticException("Result is infinite or NaN")
            return out
        }

        private fun peek(): Char? = if (index < s.length) s[index] else null

        private fun exprP(): Double {
            var v = termP()
            while (peek() == '+' || peek() == '-') {
                val op = s[index++]
                val r = termP()
                v = if (op == '+') v + r else v - r
            }
            return v
        }

        private fun termP(): Double {
            var v = facP()
            while (peek() == '*' || peek() == '/') {
                val op = s[index++]
                val r = facP()
                if (op == '/') {
                    if (r == 0.0) throw ArithmeticException("Division by zero")
                    v /= r
                } else {
                    v *= r
                }
            }
            return v
        }

        private fun facP(): Double {
            if (peek() == '-') {
                index++
                return -facP()
            }
            if (peek() == '+') {
                index++
                return facP()
            }
            if (peek() == '(') {
                index++
                val v = exprP()
                if (peek() == ')') {
                    index++
                } else {
                    throw IllegalArgumentException("Mismatched parentheses")
                }
                return v
            }

            val start = index
            while (index < s.length && (s[index].isDigit() || s[index] == '.')) {
                index++
            }
            if (start == index) throw IllegalArgumentException("Expected number at $index")
            val numStr = s.substring(start, index)
            if (numStr.count { it == '.' } > 1) throw IllegalArgumentException("Multiple dots in number")
            return numStr.toDouble()
        }
    }

    /**
     * Formats a number with user preferences (thousands separator and decimal places).
     */
    fun formatResult(
        n: Double,
        thousandsSeparator: Boolean = true,
        decimalPlaces: String = "auto"
    ): String {
        if (!n.isFinite()) return "Error"

        val roundedVal = when (decimalPlaces) {
            "0" -> BigDecimal(n).setScale(0, RoundingMode.HALF_UP).toDouble()
            "1" -> BigDecimal(n).setScale(1, RoundingMode.HALF_UP).toDouble()
            "2" -> BigDecimal(n).setScale(2, RoundingMode.HALF_UP).toDouble()
            "3" -> BigDecimal(n).setScale(3, RoundingMode.HALF_UP).toDouble()
            "4" -> BigDecimal(n).setScale(4, RoundingMode.HALF_UP).toDouble()
            else -> {
                val bd = BigDecimal(n).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
                bd.toDouble()
            }
        }

        val absVal = abs(roundedVal)
        if (absVal != 0.0 && (absVal >= 1e12 || absVal < 1e-7)) {
            return String.format(Locale.US, "%.6e", roundedVal).replace(".0+e".toRegex(), "e")
        }

        val symbols = DecimalFormatSymbols(Locale.US).apply {
            if (!thousandsSeparator) groupingSeparator = '\u0000'
        }

        val pattern = when (decimalPlaces) {
            "0" -> if (thousandsSeparator) "#,##0" else "0"
            "1" -> if (thousandsSeparator) "#,##0.0" else "0.0"
            "2" -> if (thousandsSeparator) "#,##0.00" else "0.00"
            "3" -> if (thousandsSeparator) "#,##0.000" else "0.000"
            "4" -> if (thousandsSeparator) "#,##0.0000" else "0.0000"
            else -> if (thousandsSeparator) "#,##0.##########" else "0.##########"
        }

        val df = DecimalFormat(pattern, symbols)
        return df.format(roundedVal)
    }
}
