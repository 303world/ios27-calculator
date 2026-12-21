package io.github.world303.ios27calculator.notes

import io.github.world303.ios27calculator.calc.EvalValue
import io.github.world303.ios27calculator.calc.Fmt
import io.github.world303.ios27calculator.calc.MathEngine
import io.github.world303.ios27calculator.calc.Units
import io.github.world303.ios27calculator.data.GraphSpec
import io.github.world303.ios27calculator.data.NoteData
import io.github.world303.ios27calculator.data.NoteLine
import java.util.Locale

data class GraphPlan(
    val dim: Int,
    val yVar: String?, // 2D: vertical axis variable
    val xVar: String?, // 2D: horizontal axis variable
    val zVar: String?, // 3D: height variable
    val x3Var: String? = null,
    val y3Var: String? = null,
)

data class LineEval(
    val baseText: String = "",
    val resultText: String? = null,
    val resultValue: EvalValue? = null,
    val appended: Boolean = false,
    val declaration: Boolean = false,
    val variableName: String? = null,
    val graphPlan: GraphPlan? = null,
    val error: String? = null,
    val literal: Boolean = false,
)

data class NoteAnalysis(
    val evals: List<LineEval>,
    val envBefore: List<Map<String, EvalValue>>,
)

object NotesEngine {
    private val operatorChars = setOf('+', '-', '*', '/', '^', '!', '%', '(', ')', '×', '÷', '−', '²', '³', '√', '∛')

    fun analyze(note: NoteData, degrees: Boolean = false): NoteAnalysis {
        val env = LinkedHashMap<String, EvalValue>()
        val evals = ArrayList<LineEval>(note.lines.size)
        val envs = ArrayList<Map<String, EvalValue>>(note.lines.size)
        for (line in note.lines) {
            envs.add(env.toMap())
            evals.add(evalLine(line, env, degrees))
        }
        return NoteAnalysis(evals, envs)
    }

    private fun evalLine(line: NoteLine, env: MutableMap<String, EvalValue>, degrees: Boolean): LineEval {
        if (line.kind != 0) return LineEval()
        var text = line.text.trim()
        if (text.isEmpty()) return LineEval()

        val trailingEquals = text.endsWith("=") || text.endsWith("＝")
        val eq = topLevelEquals(text)

        // Case 1: trailing "=" (pure evaluation request, e.g. "10+5=")
        // iPhone Math Notes shows the answer once the equal sign is typed.
        if (trailingEquals) {
            val lhs = text.dropLast(1).trim()
            if (lhs.isEmpty()) return LineEval(baseText = text)
            return evalExpressionLine(text, lhs, env, degrees, appendEquals = true)
        }

        // Case 2: a top-level equation somewhere in the line
        if (eq >= 0) {
            val lhs = text.substring(0, eq).trim()
            val rhs = text.substring(eq + 1).trim()
            if (rhs.isEmpty()) {
                // "Days =" while typing a declaration
                if (isIdentifier(lhs) && lhs.lowercase() !in reservedWords) {
                    return LineEval(baseText = text, declaration = true, variableName = lhs)
                }
                return LineEval(baseText = text)
            }
            if (isIdentifier(lhs) && lhs.lowercase(Locale.ROOT) !in reservedWords) {
                return try {
                    val value = MathEngine.evaluate(rhs, env, degrees)
                    env[lhs] = value
                    val literal = isLiteral(rhs)
                    LineEval(
                        baseText = text,
                        resultText = Fmt.formatValue(value),
                        resultValue = value,
                        appended = !literal,
                        declaration = true,
                        variableName = lhs,
                        literal = literal,
                    )
                } catch (e: Exception) {
                    val plan = graphPlanFor(lhs, rhs, env)
                    if (plan != null) {
                        LineEval(baseText = text, graphPlan = plan, declaration = true, variableName = lhs)
                    } else {
                        LineEval(baseText = text, error = e.message ?: "Error", declaration = true, variableName = lhs)
                    }
                }
            } else {
                // LHS is an expression or a typed "= value" leftover; evaluate LHS only when possible.
                val lhsValue = try {
                    MathEngine.evaluate(lhs, env, degrees)
                } catch (e: Exception) {
                    null
                }
                if (lhsValue != null) {
                    return LineEval(
                        baseText = text,
                        resultText = Fmt.formatValue(lhsValue),
                        resultValue = lhsValue,
                        appended = true,
                    )
                }
                val plan = graphPlanForGeneral(lhs, rhs, env)
                if (plan != null) return LineEval(baseText = text, graphPlan = plan)
                return LineEval(baseText = text)
            }
        }

        // Case 3: plain expression (no equal sign yet) — iPhone does not append an answer
        // until the user types "=" (Insert Results) or taps Solve (Suggest Results).
        return evalExpressionLine(text, text, env, degrees, appendEquals = false)
    }

    private fun evalExpressionLine(
        displayText: String,
        expression: String,
        env: Map<String, EvalValue>,
        degrees: Boolean,
        appendEquals: Boolean,
    ): LineEval {
        val cleaned = trimTrailingOperators(expression)
        if (cleaned.isEmpty()) return LineEval(baseText = displayText)
        return try {
            val v = MathEngine.evaluate(cleaned, env, degrees)
            LineEval(
                baseText = displayText,
                resultText = Fmt.formatValue(v),
                resultValue = v,
                appended = appendEquals,
            )
        } catch (e: Exception) {
            LineEval(baseText = displayText, error = e.message ?: "Error")
        }
    }

    private fun trimTrailingOperators(s: String): String {
        var end = s.length
        while (end > 0) {
            val c = s[end - 1]
            if (c == '+' || c == '-' || c == '*' || c == '/' || c == '^' || c == '×' || c == '÷' || c == '−') {
                end--
            } else if (c == '(') {
                // "sin(" without an argument: drop the whole function token as well
                var start = end - 1
                while (start > 0 && (s[start - 1].isLetter() || s[start - 1] == '√' || s[start - 1] == '∛')) start--
                end = start
            } else break
        }
        return s.substring(0, end).trim()
    }

    /** Index of a single top-level '=' (not part of >= <= != ==). */
    fun topLevelEquals(text: String): Int {
        var depth = 0
        for (i in text.indices) {
            val c = text[i]
            when (c) {
                '(', '（' -> depth++
                ')', '）' -> depth--
                '=', '＝' -> if (depth == 0) {
                    val prev = if (i > 0) text[i - 1] else ' '
                    val next = if (i + 1 < text.length) text[i + 1] else ' '
                    if (prev !in "<>!=" && next != '=') return i
                }
            }
        }
        return -1
    }

    fun isIdentifier(s: String): Boolean = s.isNotEmpty() && s.all { it.isLetter() && it.code < 128 }

    private val reservedWords = setOf("sin", "cos", "tan", "ln", "log", "sqrt", "abs", "pi", "e", "in", "to")

    private val identifierRegex = Regex("[A-Za-z_µ°][A-Za-z0-9_]*")
    private val constants = setOf("pi", "e", "tau")

    fun freeVariables(expression: String, env: Map<String, EvalValue>): List<String> {
        val result = LinkedHashSet<String>()
        for (m in identifierRegex.findAll(expression)) {
            val name = m.value
            val lower = name.lowercase(Locale.ROOT)
            if (name.length > 1 && lower in constants) continue
            if (isFunctionName(lower)) continue
            if (env.containsKey(name)) continue
            val before = expression.getOrNull(m.range.first - 1)
            // A unit written immediately after a number: "50m", "3.5kg".
            if (Units.lookup(name) != null && before != null && (before.isDigit() || before == '.')) continue
            if (name.length == 1) {
                result.add(name)
            } else if (name.all { it.isLetter() }) {
                // "at" with a defined leaves t; "xy" leaves both x and y.
                for (ch in name) {
                    val s = ch.toString()
                    if (!env.containsKey(s)) result.add(s)
                }
            } else {
                result.add(name)
            }
        }
        return result.toList()
    }

    private fun isFunctionName(lower: String): Boolean = lower in setOf(
        "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh", "asinh", "acosh", "atanh",
        "ln", "log", "log10", "log2", "exp", "sqrt", "cbrt", "abs", "floor", "ceil", "round", "sign",
        "fact", "factorial", "root", "pow", "min", "max", "mod", "rand", "random",
    )

    private fun graphPlanFor(lhs: String, rhs: String, env: Map<String, EvalValue>): GraphPlan? {
        val free = freeVariables(rhs, env)
        if (free.isEmpty()) return null
        if (free.contains(lhs)) return null
        if (free.size == 1) {
            return GraphPlan(dim = 2, yVar = lhs, xVar = free[0], zVar = null)
        }
        if (free.size == 2) {
            // 3D graphs read z = f(x, y); keep the free variables as axes.
            val xs = free.firstOrNull { it.equals("x", ignoreCase = true) } ?: free[0]
            val ys = free.firstOrNull { it.equals("y", ignoreCase = true) } ?: free.first { it != xs }
            return GraphPlan(dim = 3, yVar = null, xVar = null, zVar = lhs, x3Var = xs, y3Var = ys)
        }
        return null
    }

    private fun graphPlanForGeneral(lhs: String, rhs: String, env: Map<String, EvalValue>): GraphPlan? {
        val freeL = freeVariables(lhs, env)
        val freeR = freeVariables(rhs, env)
        val all = (freeL + freeR).distinct()
        if (all.size == 2) {
            // Treat the first free variable as y and the other as x.
            return GraphPlan(dim = 2, yVar = all[0], xVar = all[1], zVar = null)
        }
        if (all.size == 3) {
            return GraphPlan(dim = 3, yVar = null, xVar = null, zVar = "z", x3Var = all[0], y3Var = all[1])
        }
        return null
    }

    fun splitEquation(text: String): Pair<String, String>? {
        val i = topLevelEquals(text)
        if (i < 0) return null
        return text.substring(0, i).trim() to text.substring(i + 1).trim()
    }

    fun evalGraph2D(rhs: String, env: Map<String, EvalValue>, xVar: String, x: Double): Double? {
        val local = HashMap(env)
        local[xVar] = EvalValue(x)
        return try {
            val v = MathEngine.evaluate(rhs, local, degrees = false)
            if (v.unit != null) null else v.number.takeIf { it.isFinite() }
        } catch (e: Exception) {
            null
        }
    }

    fun evalGraph3D(rhs: String, env: Map<String, EvalValue>, xVar: String, yVar: String, x: Double, y: Double): Double? {
        val local = HashMap(env)
        local[xVar] = EvalValue(x)
        local[yVar] = EvalValue(y)
        return try {
            val v = MathEngine.evaluate(rhs, local, degrees = false)
            if (v.unit != null) null else v.number.takeIf { it.isFinite() }
        } catch (e: Exception) {
            null
        }
    }

    private fun isLiteral(rhs: String): Boolean {
        val s = rhs.trim()
        if (s.isEmpty()) return false
        var i = 0
        // optional leading currency symbol
        if (s[0] in "$€£¥￥₩₹₽₺₪₦฿₱₫৳₸") i = 1
        // number
        var sawDigit = false
        while (i < s.length && (s[i].isDigit() || s[i] == '.' || s[i] == ',')) {
            if (s[i].isDigit()) sawDigit = true
            i++
        }
        if (!sawDigit) return false
        // exponent
        if (i < s.length && (s[i] == 'e' || s[i] == 'E') && i + 1 < s.length &&
            (s[i + 1].isDigit() || s[i + 1] == '-' || s[i + 1] == '+')
        ) {
            var j = i + 1
            if (s[j] == '-' || s[j] == '+') j++
            if (j < s.length && s[j].isDigit()) {
                while (j < s.length && s[j].isDigit()) j++
                i = j
            }
        }
        if (i == s.length) return true
        // optional unit
        val rest = s.substring(i).trim()
        if (rest.isEmpty()) return true
        if (rest.any { it in operatorChars }) return false
        val unit = Units.lookup(rest) ?: Units.lookup(rest.replace(" ", ""))
        return unit != null
    }

    /** For a line with a graph, get its RHS given the graph spec. */
    fun graphRhs(text: String): String? = splitEquation(text)?.second

    fun graphIdOf(line: NoteLine): String? = line.graph?.id

    fun defaultGraphSpec(dim: Int): GraphSpec = GraphSpec(
        id = java.util.UUID.randomUUID().toString(),
        dim = dim,
    )
}
