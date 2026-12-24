package io.github.world303.ios27calculator.calc

import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh
import kotlin.random.Random

class EvalException(message: String) : Exception(message)

data class EvalValue(val number: Double, val unit: UnitRef? = null)

/**
 * A small expression engine used by both the calculator keypad and Math Notes.
 * Supports standard operator precedence, implicit multiplication, variables (with
 * single-letter products like `at`), functions, factorials, percentages, and units.
 */
object MathEngine {
    const val INDETERMINATE_MESSAGE = "Indeterminate"
    fun evaluate(
        expression: String,
        env: Map<String, EvalValue> = emptyMap(),
        degrees: Boolean = false,
    ): EvalValue {
        val normalized = normalize(expression)
        if (normalized.isBlank()) throw EvalException("Empty expression")
        val tokens = Lexer(normalized).tokenize()
        if (tokens.isEmpty()) throw EvalException("Empty expression")
        val parser = Parser(tokens, env, degrees)
        val result = parser.parseConversion()
        if (!parser.atEnd()) throw EvalException("Unexpected '${parser.peekText()}'")
        if (!result.v.number.isFinite()) throw EvalException("Result is not finite")
        return result.v
    }

    /** Normalize typographic math symbols while preserving the usual ASCII syntax. */
    fun normalize(input: String): String {
        val sb = StringBuilder(input.length + 8)
        for (ch in input) {
            when (ch) {
                '−', '–', '—', '﹣', '－' -> sb.append('-')
                '×', '·', '∙', '✕', '✖', '＊' -> sb.append('*')
                '÷', '∕', '／' -> sb.append('/')
                '（' -> sb.append('(')
                '）' -> sb.append(')')
                '，' -> sb.append(',')
                '％' -> sb.append('%')
                '！' -> sb.append('!')
                '＋' -> sb.append('+')
                '＝' -> sb.append('=')
                '＾' -> sb.append('^')
                '　' -> sb.append(' ')
                '²' -> sb.append("^2")
                '³' -> sb.append("^3")
                'π' -> sb.append("pi")
                'ℯ' -> sb.append('e')
                'μ' -> sb.append('µ')
                '√' -> sb.append("sqrt ")
                '∛' -> sb.append("cbrt ")
                '∞' -> sb.append("Infinity")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    // ---------------------------------------------------------------------
    // Tokens
    // ---------------------------------------------------------------------

    private enum class Kind { NUM, IDENT, OP, LP, RP, COMMA, UNIT }

    private data class Token(
        val kind: Kind,
        val text: String = "",
        val num: Double = 0.0,
        val unit: UnitRef? = null,
    )

    private class Lexer(private val s: String) {
        private var i = 0
        private val out = ArrayList<Token>()

        private fun isIdentStart(c: Char) = c.isLetter() || c == '_' || c == 'µ' || c == '°'
        private fun isIdentPart(c: Char) = c.isLetterOrDigit() || c == '_' || c == 'µ'

        fun tokenize(): List<Token> {
            while (i < s.length) {
                val c = s[i]
                when {
                    c.isWhitespace() -> i++
                    c == '℃' -> { out.add(Token(Kind.IDENT, "℃")); i++ }
                    c == '℉' -> { out.add(Token(Kind.IDENT, "℉")); i++ }
                    c.isDigit() || (c == '.' && i + 1 < s.length && s[i + 1].isDigit()) -> readNumber()
                    isIdentStart(c) -> readIdent()
                    c in "$€£¥￥₩₹₽₺₪₦฿₱₫৳₸" -> {
                        val code = Currency.codeForSymbol(c.toString())
                        val ref = code?.let { Currency.unitFor(it) }
                        if (ref == null) throw EvalException("Unknown currency '$c'")
                        out.add(Token(Kind.UNIT, c.toString(), unit = ref))
                        i++
                    }
                    c == '(' -> { out.add(Token(Kind.LP, "(")); i++ }
                    c == ')' -> { out.add(Token(Kind.RP, ")")); i++ }
                    c == ',' -> { out.add(Token(Kind.COMMA, ",")); i++ }
                    c == '+' || c == '-' || c == '*' || c == '/' || c == '^' || c == '!' || c == '%' -> {
                        out.add(Token(Kind.OP, c.toString())); i++
                    }
                    c == '=' -> throw EvalException("Unexpected '='")
                    else -> throw EvalException("Unknown character '$c'")
                }
            }
            return out
        }

        private fun readNumber() {
            val start = i
            var seenDot = false
            while (i < s.length) {
                val c = s[i]
                if (c.isDigit()) {
                    i++
                } else if (c == ',' && !seenDot && i + 4 <= s.length &&
                    s.substring(i + 1, i + 4).all { it.isDigit() } &&
                    (i + 4 >= s.length || !s[i + 4].isDigit())
                ) {
                    // Thousands separator
                    i++
                } else if (c == '.' && !seenDot) {
                    seenDot = true
                    i++
                } else break
            }
            // Scientific notation: only when an exponent digit follows.
            if (i < s.length && (s[i] == 'E' || s[i] == 'e')) {
                var j = i + 1
                if (j < s.length && (s[j] == '+' || s[j] == '-')) j++
                if (j < s.length && s[j].isDigit()) {
                    i = j
                    while (i < s.length && s[i].isDigit()) i++
                }
            }
            val text = s.substring(start, i).replace(",", "")
            val value = text.toDoubleOrNull() ?: throw EvalException("Bad number '$text'")
            out.add(Token(Kind.NUM, text, value))
        }

        private fun readIdent() {
            val start = i
            if (s[i] == '°') {
                i++
                if (i < s.length && s[i].isLetter()) i++
                out.add(Token(Kind.IDENT, s.substring(start, i)))
                return
            }
            i++
            while (i < s.length && isIdentPart(s[i])) i++
            out.add(Token(Kind.IDENT, s.substring(start, i)))
        }
    }

    // ---------------------------------------------------------------------
    // Parser
    // ---------------------------------------------------------------------

    private data class PV(val v: EvalValue, val percent: Boolean = false)

    private class Parser(
        private val tokens: List<Token>,
        private val env: Map<String, EvalValue>,
        private val degrees: Boolean,
    ) {
        private var pos = 0

        fun atEnd() = pos >= tokens.size
        fun peekText(): String = if (pos < tokens.size) tokens[pos].text else "<end>"
        private fun peek(offset: Int = 0): Token? = tokens.getOrNull(pos + offset)
        private fun next(): Token = tokens[pos++]
        private fun isOp(t: Token?, op: Char) = t != null && t.kind == Kind.OP && t.text[0] == op
        private fun isKeyword(t: Token?, word: String) =
            t != null && t.kind == Kind.IDENT && t.text.equals(word, ignoreCase = true)

        private val conversionKeywords = setOf("in", "to")

        fun parseConversion(): PV {
            val left = parseAdditive()
            val t = peek()
            if (t != null && t.kind == Kind.IDENT && t.text.lowercase(Locale.ROOT) in conversionKeywords) {
                val save = pos
                pos++
                val target = parseTargetUnit()
                if (target == null) {
                    pos = save
                    return left
                }
                val from = left.v.unit ?: throw EvalException("No unit to convert")
                if (from.categoryId != target.categoryId) throw EvalException("Cannot convert units")
                val converted = Units.convert(left.v.number, from, target)
                return PV(EvalValue(converted, target))
            }
            return left
        }

        private fun parseTargetUnit(): UnitRef? {
            val t = peek() ?: return null
            if (t.kind == Kind.UNIT) {
                pos++
                return t.unit
            }
            if (t.kind != Kind.IDENT) return null
            val first = t.text
            if (first.equals("per", true)) return null
            Units.lookup(first)?.let { pos++; return it }
            // Two-word unit names like "fluid ounces" or "nautical miles".
            val second = peek(1)
            if (second != null && second.kind == Kind.IDENT) {
                val combined = first + second.text
                Units.lookup(combined)?.let { pos += 2; return it }
                Units.lookup("$first ${second.text}")?.let { pos += 2; return it }
            }
            return null
        }

        private fun parseAdditive(): PV {
            var left = parseMultiplicative()
            while (true) {
                val t = peek()
                if (t != null && t.kind == Kind.OP && (t.text == "+" || t.text == "-")) {
                    pos++
                    val right = parseMultiplicative()
                    var rv = right.v
                    if (right.percent) {
                        // A percentage added to / subtracted from a value is relative to that value.
                        rv = if (left.v.unit != null && rv.unit == null) {
                            EvalValue(left.v.number * rv.number, left.v.unit)
                        } else {
                            EvalValue(left.v.number * rv.number)
                        }
                    }
                    left = PV(add(left.v, rv, subtract = t.text == "-"))
                } else break
            }
            return left
        }

        private fun startsImplicitFactor(): Boolean {
            val t = peek() ?: return false
            return when (t.kind) {
                Kind.LP, Kind.UNIT -> true
                Kind.IDENT -> t.text.lowercase(Locale.ROOT) !in conversionKeywords
                else -> false
            }
        }

        private fun parseMultiplicative(): PV {
            var left = parseUnary()
            while (true) {
                val t = peek()
                if (t != null && t.kind == Kind.OP && (t.text == "*" || t.text == "/")) {
                    pos++
                    val right = parseUnary()
                    left = PV(if (t.text == "*") multiply(left.v, right.v) else divide(left.v, right.v))
                } else if (startsImplicitFactor()) {
                    val right = parseUnary()
                    left = PV(multiply(left.v, right.v))
                } else break
            }
            return left
        }

        private fun parseUnary(): PV {
            val t = peek()
            if (t != null && t.kind == Kind.OP && (t.text == "-" || t.text == "+")) {
                pos++
                val v = parseUnary()
                return if (t.text == "-") PV(negate(v.v), v.percent) else v
            }
            return parsePower()
        }

        private fun parsePower(): PV {
            var base = parsePostfix()
            val t = peek()
            if (t != null && t.kind == Kind.OP && t.text == "^") {
                pos++
                val exponent = parseUnary()
                base = PV(power(base.v, exponent.v))
            }
            return base
        }

        private fun parsePostfix(): PV {
            var v = parsePrimary().v
            var percent = false
            while (true) {
                val t = peek() ?: break
                if (t.kind == Kind.OP && t.text == "!") {
                    pos++
                    v = EvalValue(factorial(requirePlain(v)))
                } else if (t.kind == Kind.OP && t.text == "%") {
                    pos++
                    v = EvalValue(v.number / 100.0, v.unit)
                    percent = true
                } else if (t.kind == Kind.IDENT && v.unit == null && canAttachUnit(t)) {
                    val ref = Units.lookup(t.text)
                    if (ref != null) {
                        pos++
                        v = EvalValue(v.number, ref)
                        continue
                    }
                    break
                } else break
            }
            return PV(v, percent)
        }

        private fun canAttachUnit(t: Token): Boolean {
            val text = t.text
            if (text.lowercase(Locale.ROOT) in conversionKeywords) return false
            if (isFunctionName(text.lowercase(Locale.ROOT))) return false
            if (peek(1)?.kind == Kind.LP) return false
            if (env.containsKey(text)) return false
            return Units.lookup(text) != null
        }

        private fun parsePrimary(): PV {
            val t = peek() ?: throw EvalException("Unexpected end")
            when (t.kind) {
                Kind.NUM -> { pos++; return PV(EvalValue(t.num)) }
                Kind.UNIT -> {
                    pos++
                    val inner = parsePostfix()
                    if (inner.v.unit != null) throw EvalException("Duplicate unit")
                    val ref = t.unit ?: throw EvalException("Unknown unit")
                    return PV(EvalValue(inner.v.number, ref), inner.percent)
                }
                Kind.LP -> {
                    pos++
                    val inner = parseAdditive()
                    if (peek()?.kind == Kind.RP) pos++
                    // A missing closing parenthesis is tolerated so the calculator can auto-close.
                    return PV(inner.v, inner.percent)
                }
                Kind.OP -> {
                    if (t.text == "-" || t.text == "+") return parseUnary()
                    throw EvalException("Unexpected operator '${t.text}'")
                }
                Kind.IDENT -> {
                    val name = t.text
                    val lower = name.lowercase(Locale.ROOT)
                    // Function call with parentheses
                    if (peek(1)?.kind == Kind.LP && isFunctionName(lower)) {
                        pos += 2
                        val args = ArrayList<EvalValue>()
                        if (peek()?.kind != Kind.RP) {
                            while (true) {
                                args.add(parseAdditive().v)
                                val sep = peek()
                                if (sep != null && sep.kind == Kind.COMMA) { pos++; continue }
                                break
                            }
                        }
                        if (peek()?.kind == Kind.RP) pos++
                        return PV(callFunction(lower, args))
                    }
                    // Function without parentheses: sin 30, sqrt 9, rand
                    if (isFunctionName(lower)) {
                        if (lower == "rand" || lower == "random") { pos++; return PV(callFunction(lower, emptyList())) }
                        val unaryFollows = peek(1)?.let {
                            it.kind == Kind.NUM || it.kind == Kind.LP || it.kind == Kind.IDENT || it.kind == Kind.UNIT
                        } == true
                        if (unaryFollows) {
                            pos++
                            val arg = parseUnary().v
                            return PV(callFunction(lower, listOf(arg)))
                        }
                    }
                    // Variable or constant
                    pos++
                    resolveVariable(name)?.let { return PV(it) }
                    when (lower) {
                        "pi" -> return PV(EvalValue(Math.PI))
                        "e" -> return PV(EvalValue(Math.E))
                        "tau" -> return PV(EvalValue(Math.PI * 2))
                    }
                    throw EvalException("Undefined variable '$name'")
                }
                Kind.COMMA -> throw EvalException("Unexpected ','")
                Kind.RP -> throw EvalException("Unexpected ')'")
            }
        }

        private fun resolveVariable(name: String): EvalValue? {
            env[name]?.let { return it }
            if (name.length > 1) {
                var acc = 1.0
                var ok = true
                for (ch in name) {
                    val v = env[ch.toString()]
                    if (v == null || v.unit != null) { ok = false; break }
                    acc *= v.number
                }
                if (ok) return EvalValue(acc)
            }
            return null
        }

        // ---------------- Operations ----------------

        private fun requirePlain(v: EvalValue): Double {
            if (v.unit != null) throw EvalException("Unit not allowed here")
            return v.number
        }

        private fun add(a: EvalValue, b: EvalValue, subtract: Boolean): EvalValue {
            val sign = if (subtract) -1.0 else 1.0
            if (a.unit == null && b.unit == null) return EvalValue(a.number + sign * b.number)
            if (a.unit != null && b.unit != null) {
                if (a.unit.categoryId != b.unit.categoryId) throw EvalException("Incompatible units")
                val bConverted = Units.convert(b.number, b.unit, a.unit)
                return EvalValue(a.number + sign * bConverted, a.unit)
            }
            // plain +/- quantity: allow 0 as neutral
            if (a.unit == null && b.unit != null && a.number == 0.0) {
                return EvalValue(sign * b.number, b.unit)
            }
            throw EvalException("Incompatible units")
        }

        private fun multiply(a: EvalValue, b: EvalValue): EvalValue {
            return when {
                a.unit == null && b.unit == null -> EvalValue(a.number * b.number)
                a.unit != null && b.unit == null -> EvalValue(a.number * b.number, a.unit)
                a.unit == null && b.unit != null -> EvalValue(a.number * b.number, b.unit)
                else -> throw EvalException("Cannot multiply two quantities")
            }
        }

        private fun divide(a: EvalValue, b: EvalValue): EvalValue {
            if (b.number == 0.0) {
                // iPhone (iOS 26): 0 ÷ 0 shows "不确定" (Indeterminate), n ÷ 0 shows "错误".
                if (a.number == 0.0 && a.unit == null && b.unit == null) throw EvalException(INDETERMINATE_MESSAGE)
                throw EvalException("Divide by zero")
            }
            return when {
                a.unit == null && b.unit == null -> EvalValue(a.number / b.number)
                a.unit != null && b.unit == null -> EvalValue(a.number / b.number, a.unit)
                a.unit != null && b.unit != null -> {
                    if (a.unit.categoryId != b.unit.categoryId) throw EvalException("Incompatible units")
                    val bBase = b.unit.unit.toBase(b.number)
                    val aBase = a.unit.unit.toBase(a.number)
                    EvalValue(aBase / bBase)
                }
                else -> throw EvalException("Cannot divide by a quantity")
            }
        }

        private fun negate(a: EvalValue): EvalValue = EvalValue(-a.number, a.unit)

        private fun power(a: EvalValue, b: EvalValue): EvalValue {
            if (a.unit != null || b.unit != null) throw EvalException("Unit not allowed in power")
            val base = a.number
            val exp = b.number
            if (base == 0.0 && exp < 0) throw EvalException("Divide by zero")
            val r = if (base < 0 && exp != floor(exp)) Double.NaN else base.pow(exp)
            if (!r.isFinite()) throw EvalException("Result is not finite")
            return EvalValue(r)
        }

        private fun callFunction(name: String, args: List<EvalValue>): EvalValue {
            fun arg(n: Int = 0): EvalValue = args.getOrNull(n) ?: throw EvalException("Missing argument")
            fun num(n: Int = 0): Double {
                val v = arg(n)
                return if (v.unit != null && v.unit.categoryId == "angle") {
                    val rad = Units.findUnit("angle", "rad")!!
                    Units.convert(v.number, v.unit, rad)
                } else requirePlain(v)
            }
            val angleRad = { v: EvalValue ->
                if (v.unit != null) {
                    if (v.unit.categoryId != "angle") throw EvalException("Angle expected")
                    Units.convert(v.number, v.unit, Units.findUnit("angle", "rad")!!)
                } else if (degrees) Math.toRadians(v.number) else v.number
            }
            val angleOut = { rad: Double -> if (degrees) Math.toDegrees(rad) else rad }

            return when (name) {
                "sin" -> EvalValue(sin(angleRad(arg())))
                "cos" -> EvalValue(cos(angleRad(arg())))
                "tan" -> EvalValue(tan(angleRad(arg())))
                "asin" -> EvalValue(angleOut(asin(requirePlain(arg()))))
                "acos" -> EvalValue(angleOut(acos(requirePlain(arg()))))
                "atan" -> EvalValue(angleOut(atan(requirePlain(arg()))))
                "sinh" -> EvalValue(sinh(requirePlain(arg())))
                "cosh" -> EvalValue(cosh(requirePlain(arg())))
                "tanh" -> EvalValue(tanh(requirePlain(arg())))
                "asinh" -> EvalValue(Math.log(requirePlain(arg()) + sqrt(requirePlain(arg()) * requirePlain(arg()) + 1.0)))
                "acosh" -> EvalValue(ln(requirePlain(arg()) + sqrt(requirePlain(arg()) * requirePlain(arg()) - 1.0)))
                "atanh" -> {
                    val x = requirePlain(arg())
                    EvalValue(0.5 * ln((1 + x) / (1 - x)))
                }
                "ln" -> EvalValue(ln(num()))
                "log", "log10" -> {
                    if (args.size >= 2) EvalValue(log10(num(0)) / log10(num(1))) else EvalValue(log10(num()))
                }
                "log2" -> EvalValue(log2(num()))
                "exp" -> EvalValue(exp(requirePlain(arg())))
                "sqrt" -> {
                    val x = num()
                    if (x < 0) throw EvalException("Square root of negative number")
                    EvalValue(sqrt(x))
                }
                "cbrt" -> EvalValue(cbrt(num()))
                "abs" -> EvalValue(abs(requirePlain(arg())))
                "floor" -> EvalValue(floor(requirePlain(arg())))
                "ceil" -> EvalValue(ceil(requirePlain(arg())))
                "round" -> EvalValue(round(requirePlain(arg())))
                "sign" -> EvalValue(sign(requirePlain(arg())))
                "fact", "factorial" -> EvalValue(factorial(requirePlain(arg())))
                "root" -> {
                    val x = num(0)
                    val n = num(1)
                    if (x < 0 && floor(n) % 2.0 == 0.0) throw EvalException("Even root of negative number")
                    val r = if (x < 0) -(-x).pow(1.0 / n) else x.pow(1.0 / n)
                    EvalValue(r)
                }
                "pow" -> EvalValue(power(arg(0), arg(1)).number)
                "min" -> {
                    if (args.isEmpty()) throw EvalException("Missing argument")
                    EvalValue(args.minOf { requirePlain(it) })
                }
                "max" -> {
                    if (args.isEmpty()) throw EvalException("Missing argument")
                    EvalValue(args.maxOf { requirePlain(it) })
                }
                "mod" -> {
                    val a = requirePlain(arg(0)); val b = requirePlain(arg(1))
                    if (b == 0.0) throw EvalException("Divide by zero")
                    EvalValue(a - b * floor(a / b))
                }
                "rand", "random" -> EvalValue(Random.nextDouble())
                else -> throw EvalException("Unknown function '$name'")
            }
        }
    }

    private val functionNames = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh",
        "asinh", "acosh", "atanh", "ln", "log", "log10", "log2", "exp", "sqrt", "cbrt",
        "abs", "floor", "ceil", "round", "sign", "fact", "factorial", "root", "pow",
        "min", "max", "mod", "rand", "random",
    )

    private fun isFunctionName(lower: String): Boolean = lower in functionNames

    fun factorial(x: Double): Double {
        if (x < 0 || x != floor(x) || x > 170) throw EvalException("Factorial is undefined")
        var r = 1.0
        var i = 2
        while (i <= x.toInt()) { r *= i; i++ }
        return r
    }

    /** True when the text contains any digit. */
    fun looksNumeric(text: String): Boolean = text.any { it.isDigit() }

    fun evaluateOrNull(
        expression: String,
        env: Map<String, EvalValue> = emptyMap(),
        degrees: Boolean = false,
    ): EvalValue? = try {
        evaluate(expression, env, degrees)
    } catch (e: Exception) {
        null
    }
}
