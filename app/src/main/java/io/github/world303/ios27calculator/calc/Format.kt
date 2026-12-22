package io.github.world303.ios27calculator.calc

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

object Fmt {
    private fun groupInteger(intPart: String): String {
        val neg = intPart.startsWith("-")
        val digits = if (neg) intPart.substring(1) else intPart
        if (digits.length <= 3) return intPart
        val sb = StringBuilder()
        val first = digits.length % 3
        var i = 0
        if (first > 0) {
            sb.append(digits, 0, first)
            i = first
        }
        while (i < digits.length) {
            if (sb.isNotEmpty()) sb.append(',')
            sb.append(digits, i, i + 3)
            i += 3
        }
        return if (neg) "-$sb" else sb.toString()
    }

    /** Group the integer parts of every numeric literal in a display expression. */
    fun groupExpression(expr: String): String {
        if (expr.isEmpty()) return expr
        val sb = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c.isDigit() || (c == '.' && i + 1 < expr.length && expr[i + 1].isDigit() &&
                        (i == 0 || !expr[i - 1].isLetterOrDigit()))) {
                val start = i
                var hasExponent = false
                while (i < expr.length && expr[i].isDigit()) i++
                if (i < expr.length && expr[i] == '.') {
                    i++
                    while (i < expr.length && expr[i].isDigit()) i++
                }
                if (i < expr.length && (expr[i] == 'E' || expr[i] == 'e') &&
                    i + 1 < expr.length && (expr[i + 1].isDigit() || expr[i + 1] == '-' || expr[i + 1] == '+')) {
                    val next = if (expr[i + 1] == '-' || expr[i + 1] == '+') i + 2 else i + 1
                    if (next < expr.length && expr[next].isDigit()) {
                        hasExponent = true
                        i++
                        if (i < expr.length && (expr[i] == '-' || expr[i] == '+')) i++
                        while (i < expr.length && expr[i].isDigit()) i++
                    }
                }
                val num = expr.substring(start, i)
                if (hasExponent) {
                    sb.append(num)
                } else {
                    val dot = num.indexOf('.')
                    if (dot >= 0) {
                        sb.append(groupInteger(num.substring(0, dot))).append(num.substring(dot))
                    } else {
                        sb.append(groupInteger(num))
                    }
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    /** iOS Calculator-like number formatting. */
    fun formatPlain(value: Double, maxDecimals: Int = 10, grouping: Boolean = true): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        if (value == 0.0) return "0"
        val a = abs(value)
        if (a < 1e-13) return "0"
        if (a >= 1e15 || a < 1e-9) {
            // iPhone Calculator: lowercase "e", no "+" for positive exponents and no zero
            // padding (e.g. 1.1e7, 5.6e-5, 1e10).
            val s = String.format(Locale.US, "%.9E", value)
            val eIdx = s.indexOf('E')
            var mantissa = s.substring(0, eIdx)
            val exp = s.substring(eIdx + 1).toIntOrNull() ?: 0
            if (mantissa.contains('.')) {
                mantissa = mantissa.trimEnd('0').trimEnd('.')
            }
            return mantissa + "e" + exp
        }
        val intDigits = floor(log10(a)).toInt() + 1
        val decimals = (15 - intDigits).coerceIn(0, maxDecimals)
        val bd = BigDecimal(value).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros()
        var plain = bd.toPlainString()
        if (plain == "-0") plain = "0"
        if (!grouping) return plain
        val neg = plain.startsWith("-")
        if (neg) plain = plain.substring(1)
        val dot = plain.indexOf('.')
        return if (dot >= 0) {
            (if (neg) "-" else "") + groupInteger(plain.substring(0, dot)) + plain.substring(dot)
        } else {
            (if (neg) "-" else "") + groupInteger(plain)
        }
    }

    /** Full user-facing formatting including units and currencies. */
    fun formatValue(value: EvalValue, grouping: Boolean = true): String {
        val unit = value.unit
        if (unit == null) {
            return formatPlain(value.number, 10, grouping)
        }
        if (unit.unit.currency) {
            val code = unit.unit.id
            val symbol = Currency.symbolFor(code)
            val neg = value.number < 0
            val a = abs(value.number)
            val body = if (a >= 1000.0) {
                // Force cents for larger amounts, as in Math Notes.
                val bd = BigDecimal(value.number).setScale(2, RoundingMode.HALF_UP)
                val plain = Fmt.formatPlain(bd.toDouble(), 2, grouping)
                if (!plain.contains('.')) "$plain.00" else plain
            } else {
                val plain = formatPlain(a, 2, grouping)
                plain
            }
            return (if (neg) "-" else "") + symbol + body
        }
        return formatPlain(value.number, 10, grouping) + " " + unit.unit.id
    }

    /** Convert-mode result: keeps 6 significant digits, at least 2 decimals when fractional. */
    fun formatConvert(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        if (value == 0.0) return "0"
        val a = abs(value)
        if (a >= 1e15 || a < 1e-9) return formatPlain(value, 6, grouping = true)
        val intDigits = floor(log10(a)).toInt() + 1
        val decimals = (6 - intDigits).coerceIn(2, 6)
        return formatPlain(value, decimals, grouping = true)
    }

    /** Rounds to a short string for inserting into the scratch display. */
    fun resultForInsert(value: Double): String {
        return formatPlain(value, 10, grouping = false)
    }

    /** 1 USD = rate units helper. */
    fun rate(code: String): Double = Currency.rates[code] ?: 1.0

    fun pow10(n: Int): Double = 10.0.pow(n.toDouble())

    /** Format the two-line display block number the same way as the calculator. */
    fun calcDisplay(value: Double): String = formatPlain(value, 10, grouping = true)
}
