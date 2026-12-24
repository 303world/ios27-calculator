package io.github.world303.ios27calculator.calc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.world303.ios27calculator.data.CalcSession
import io.github.world303.ios27calculator.data.HistoryEntry
import io.github.world303.ios27calculator.data.SettingsData
import java.util.Locale
import kotlin.math.pow
import kotlin.random.Random

enum class CalcMode { Basic, Scientific, Convert }

/** Everything CalculatorState needs from persistent storage; AppStore implements this. */
interface CalcPersistence {
    val settings: SettingsData
    fun updateSettings(transform: (SettingsData) -> SettingsData)
    fun addHistory(expr: String, result: String, mode: Int)
    /** Hidden "easter egg" formulas; default empty so tests/fakes don't need to implement it. */
    val easterEggs: List<io.github.world303.ios27calculator.data.EasterEggEntry>
        get() = emptyList()
}

data class LastOp(val op: Char, val operand: Double, val percent: Boolean)

class CalculatorState(private val store: CalcPersistence, restored: CalcSession? = null) {
    var mode by mutableStateOf(
        // The iPhone app restores only Basic or Scientific on launch - Convert is never
        // the remembered "last opened" mode.
        CalcMode.entries.getOrElse(store.settings.lastMode) { CalcMode.Basic }
            .let { if (it == CalcMode.Convert) CalcMode.Basic else it }
    )

    /** Raw expression being edited (display symbols, ungrouped numbers). */
    var expr by mutableStateOf("")
        private set
    var justEvaluated by mutableStateOf(false)
        private set
    var evaluatedExpr by mutableStateOf("")
        private set
    var resultValue by mutableStateOf<EvalValue?>(null)
        private set
    var errorText by mutableStateOf<String?>(null)
        private set
    var second by mutableStateOf(false)
        private set
    var radians by mutableStateOf(store.settings.radians)
        private set
    var memory by mutableStateOf(0.0)
        private set

    private var lastOp by mutableStateOf<LastOp?>(null)

    // Convert mode units (persisted as "category|unit")
    var convertFrom by mutableStateOf(loadUnit(store.settings.convertFromId, "length", "m"))
    var convertTo by mutableStateOf(loadUnit(store.settings.convertToId, "length", "ft"))
    /** Which convert field receives typed input: 0 = the top (from) field, 1 = the bottom (to) field. */
    var convertFocus by mutableStateOf(0)
    /** True when Convert was entered from Basic (iPhone then shows the basic 4-column keypad). */
    var convertFromBasic by mutableStateOf(false)
        private set
    /** Custom text shown instead of a numeric result when a hidden "egg" formula matched. */
    var customResult by mutableStateOf<String?>(null)
        private set

    private fun loadUnit(saved: String, defaultCat: String, defaultUnit: String): UnitRef {
        if (saved.contains('|')) {
            val parts = saved.split('|')
            if (parts.size == 2) Units.findUnit(parts[0], parts[1])?.let { return it }
        }
        return Units.findUnit(defaultCat, defaultUnit)!!
    }

    private fun ensureCompatibleUnits() {
        if (convertFrom.categoryId != convertTo.categoryId || convertFrom.unit.id == convertTo.unit.id) {
            val partner = Units.partnerForFrom(convertFrom)
            if (partner != null && partner.categoryId == convertFrom.categoryId) convertTo = partner
        }
    }

    init {
        ensureCompatibleUnits()
        restoreSession(restored)
    }

    private fun restoreSession(s: CalcSession?) {
        if (s == null) return
        if (s.expr.isEmpty() && !s.justEvaluated) return
        expr = s.expr
        justEvaluated = s.justEvaluated
        evaluatedExpr = s.evaluatedExpr
        val r = s.result
        if (r != null && r.isFinite()) resultValue = EvalValue(r)
        if (s.lastOp.isNotEmpty()) lastOp = LastOp(s.lastOp[0], s.lastOpOperand, s.lastOpPercent)
        // Repair any inconsistent saved data.
        if (justEvaluated && resultValue == null) {
            justEvaluated = false
            evaluatedExpr = ""
        }
        if (!justEvaluated && expr.isEmpty()) evaluatedExpr = ""
    }

    /** Snapshot of the visible input/result, persisted after every change (like the iPhone app). */
    fun sessionSnapshot(): CalcSession {
        val op = lastOp
        val r = resultValue?.number
        return CalcSession(
            expr = expr,
            justEvaluated = justEvaluated,
            evaluatedExpr = evaluatedExpr,
            result = if (justEvaluated && r != null && r.isFinite()) r else null,
            lastOp = op?.op?.toString() ?: "",
            lastOpOperand = op?.operand ?: 0.0,
            lastOpPercent = op?.percent ?: false,
        )
    }

    private fun persistUnits() {
        store.updateSettings {
            it.copy(
                convertFromId = convertFrom.categoryId + "|" + convertFrom.unit.id,
                convertToId = convertTo.categoryId + "|" + convertTo.unit.id,
            )
        }
    }

    private val angleRadUnit: UnitRef get() = Units.findUnit("angle", "rad")!!

    // ------------------------------------------------------------------
    // Derived display strings
    // ------------------------------------------------------------------

    val clearLabel: String get() = if (justEvaluated || expr.isEmpty() || errorText != null) "AC" else "C"

    val mainDisplay: String
        get() {
            if (errorText != null) {
                return if (errorText == MathEngine.INDETERMINATE_MESSAGE) "Indeterminate" else "Error"
            }
            if (justEvaluated) {
                customResult?.let { return it }
                val v = resultValue
                return if (v != null) Fmt.formatValue(v) else "0"
            }
            if (expr.isEmpty()) return "0"
            return Fmt.groupExpression(expr)
        }

    val subDisplay: String
        get() {
            // On an error the iPhone keeps the attempted expression above the message (0÷0 → 不确定).
            if (errorText != null) {
                val shown = if (expr.isNotEmpty()) expr else evaluatedExpr
                return if (shown.isEmpty()) "" else Fmt.groupExpression(shown)
            }
            if (!justEvaluated) return ""
            return Fmt.groupExpression(evaluatedExpr)
        }

    fun currentValue(): EvalValue? {
        if (errorText != null) return null
        if (justEvaluated) return resultValue
        val cleaned = trimForPreview(expr)
        if (cleaned.isEmpty()) return null
        return MathEngine.evaluateOrNull(cleaned, emptyMap(), degrees = !radians)
    }

    // ------------------------------------------------------------------
    // Mode and settings
    // ------------------------------------------------------------------

    fun selectMode(newMode: CalcMode) {
        if (mode == newMode) return
        if (newMode == CalcMode.Convert) convertFromBasic = (mode == CalcMode.Basic)
        mode = newMode
        if (newMode == CalcMode.Convert) convertFocus = 0
        errorText = null
        second = false
        if (newMode == CalcMode.Convert) foldExprForConvertInput()
        // Remember Basic/Scientific across launches; Convert is deliberately not persisted.
        if (newMode != CalcMode.Convert) {
            store.updateSettings { it.copy(lastMode = newMode.ordinal) }
        }
    }

    fun toggleAngle() {
        radians = !radians
        store.updateSettings { it.copy(radians = radians) }
    }

    fun toggleSecond() {
        second = !second
    }

    /** iOS lets you type into either convert field; switching fields starts a fresh value. */
    fun focusConvertField(target: Int) {
        val clamped = if (target == 1) 1 else 0
        if (convertFocus == clamped) return
        convertFocus = clamped
        clearAll()
    }

    fun swapConvertUnits() {
        val f = convertFrom
        convertFrom = convertTo
        convertTo = f
        persistUnits()
    }

    fun chooseConvertFrom(unit: UnitRef) {
        val oldFrom = convertFrom
        if (unit.categoryId != convertTo.categoryId) {
            // iOS keeps both fields compatible: picking a unit in a new category
            // resets the other field to that category's default partner.
            Units.partnerForFrom(unit)?.let { convertTo = it }
        } else if (unit.unit.id == convertTo.unit.id) {
            convertTo = oldFrom
        }
        convertFrom = unit
        persistUnits()
    }

    fun chooseConvertTo(unit: UnitRef) {
        val oldTo = convertTo
        if (unit.categoryId != convertFrom.categoryId) {
            Units.partnerForTo(unit)?.let { convertFrom = it }
        } else if (unit.unit.id == convertFrom.unit.id) {
            convertFrom = oldTo
        }
        convertTo = unit
        persistUnits()
    }

    fun convertResult(): EvalValue? {
        val v = currentValue() ?: EvalValue(0.0)
        if (v.unit != null) return null
        if (convertFrom.categoryId != convertTo.categoryId) return null
        val from = if (convertFocus == 1) convertTo else convertFrom
        val to = if (convertFocus == 1) convertFrom else convertTo
        return try {
            val r = Units.convert(v.number, from, to)
            if (r.isFinite()) EvalValue(r) else null
        } catch (_: Exception) {
            null
        }
    }

    // ------------------------------------------------------------------
    // Editing
    // ------------------------------------------------------------------

    private fun clearErrorIfNeeded() {
        if (errorText != null) {
            errorText = null
            justEvaluated = false
            evaluatedExpr = ""
            expr = ""
            resultValue = null
            customResult = null
        }
    }

    private fun beginFreshIfEvaluated() {
        if (justEvaluated) {
            expr = ""
            justEvaluated = false
            evaluatedExpr = ""
            resultValue = null
            customResult = null
        }
    }

    fun clearAll() {
        expr = ""
        justEvaluated = false
        evaluatedExpr = ""
        resultValue = null
        errorText = null
        lastOp = null
        second = false
        customResult = null
    }

    /**
     * Convert fields only hold plain numbers. If the calculator was left with a pending
     * expression (e.g. "0÷1234"), typing digits in Convert used to append to that expression
     * so the shown value never changed — collapse it to its numeric value first.
     */
    private fun foldExprForConvertInput() {
        if (mode != CalcMode.Convert) return
        if (expr.isEmpty() || isPlainNumber(expr)) return
        val v = currentValue()?.number
        expr = if (v != null && v.isFinite()) Fmt.resultForInsert(v) else ""
        justEvaluated = false
        evaluatedExpr = ""
        resultValue = null
        customResult = null
    }

    fun pressDigit(d: Char) {
        clearErrorIfNeeded()
        foldExprForConvertInput()
        beginFreshIfEvaluated()
        val token = trailingNumberToken()
        if (token != null) {
            if (token.count { it.isDigit() } >= 15) return
            if (token == "0") {
                expr = expr.dropLast(1) + d
                return
            }
            if (token == "-0" || token == "−0") {
                expr = expr.dropLast(1) + d
                return
            }
            expr += d
            return
        }
        val last = expr.lastOrNull()
        if (last == null || last in "+−-×÷*/^(" || last == 'E') {
            expr += d
        } else {
            // After a completed operand (')', π, e, !, %, ² ...) begin a new entry.
            expr = d.toString()
        }
    }

    fun pressDot() {
        clearErrorIfNeeded()
        foldExprForConvertInput()
        beginFreshIfEvaluated()
        val token = trailingNumberToken()
        if (token != null) {
            if (token.contains('.') || token.contains('E')) return
            expr += "."
            return
        }
        val last = expr.lastOrNull()
        if (last == null || last in "+−-×÷*/^(") {
            expr += "0."
        } else {
            expr = "0."
        }
    }

    fun pressOperator(op: Char) {
        clearErrorIfNeeded()
        if (customResult != null) {
            // After a custom egg result, an operator starts a fresh expression from 0.
            customResult = null
            justEvaluated = false
            evaluatedExpr = ""
            resultValue = null
            expr = ""
        }
        if (justEvaluated) {
            val v = resultValue ?: EvalValue(0.0)
            expr = Fmt.resultForInsert(v.number) + op
            justEvaluated = false
            evaluatedExpr = ""
            return
        }
        if (expr.isEmpty()) {
            expr = "0$op"
            return
        }
        val last = expr.last()
        if (last == '(') {
            if (op == '−' || op == '-') expr += '−'
            return
        }
        if (last in "+−×÷^") {
            // Unary minus after another operator stays.
            if (last == '−' && expr.length >= 2 && expr[expr.length - 2] in "+−×÷^(") {
                expr += op
            } else {
                expr = expr.dropLast(1) + op
            }
            return
        }
        expr += op
    }

    fun pressOpenParen() {
        clearErrorIfNeeded()
        beginFreshIfEvaluated()
        expr += "("
    }

    fun pressCloseParen() {
        clearErrorIfNeeded()
        beginFreshIfEvaluated()
        var depth = 0
        for (c in expr) {
            if (c == '(') depth++ else if (c == ')') depth--
        }
        if (depth > 0) expr += ")"
    }

    fun pressFunction(name: String) {
        clearErrorIfNeeded()
        if (justEvaluated) {
            val v = resultValue?.number ?: 0.0
            expr = name + "(" + Fmt.resultForInsert(v) + ")"
            justEvaluated = false
            evaluatedExpr = ""
            return
        }
        // The trig button inserts a function call; a previously typed value is replaced if it is the whole entry.
        expr += "$name("
    }

    fun pressConstant(c: String) {
        clearErrorIfNeeded()
        beginFreshIfEvaluated()
        expr += c
    }

    fun pressPercent() {
        clearErrorIfNeeded()
        if (justEvaluated) {
            val v = resultValue?.number ?: 0.0
            expr = Fmt.resultForInsert(v) + "%"
            justEvaluated = false
            evaluatedExpr = ""
            return
        }
        if (trailingNumberToken() != null && !expr.endsWith("%")) expr += "%"
    }

    fun pressEE() {
        clearErrorIfNeeded()
        beginFreshIfEvaluated()
        val token = trailingNumberToken()
        if (token != null && !token.contains('E')) {
            expr += "E"
        } else if (expr.isEmpty() || expr.last() in "+−×÷(") {
            expr += "1E"
        }
    }

    fun pressRand() {
        clearErrorIfNeeded()
        beginFreshIfEvaluated()
        val r = String.format(Locale.US, "%.8f", Random.nextDouble()).trimEnd('0').trimEnd('.')
        val token = trailingNumberToken()
        if (token != null) {
            val start = expr.length - token.length
            expr = expr.substring(0, start) + r
        } else {
            expr += r
        }
    }

    fun pressToggleSign() {
        clearErrorIfNeeded()
        if (justEvaluated) {
            val v = resultValue?.number ?: 0.0
            val raw = Fmt.resultForInsert(v)
            expr = if (raw.startsWith("-")) raw.substring(1) else "−$raw"
            justEvaluated = false
            evaluatedExpr = ""
            resultValue = null
            return
        }
        val token = trailingNumberToken()
        if (token != null) {
            val start = expr.length - token.length
            val prev = if (start > 0) expr[start - 1] else null
            val unaryMinus = prev == '−' && (start - 1 == 0 || expr[start - 2] in "+−×÷^(")
            if (unaryMinus) {
                expr = expr.substring(0, start - 1) + token
            } else if (start > 0 && prev != null && prev.isDigit()) {
                expr = expr + "×−" + token
            } else {
                expr = expr.substring(0, start) + "−" + token
            }
            return
        }
        val last = expr.lastOrNull()
        if (last == ')' || last == 'π' || last == 'e' || last == '!' || last == '%' || last == '²' || last == '³') {
            expr = if (last == ')' || last == 'π' || last == 'e' || last == '!' || last == '%' || last == '²' || last == '³') {
                "−($expr)"
            } else expr
        } else if (expr.isEmpty()) {
            expr = "−"
        }
    }

    fun pressPostfix(kind: String) {
        clearErrorIfNeeded()
        if (justEvaluated) {
            val v = resultValue?.number ?: 0.0
            expr = Fmt.resultForInsert(v)
            justEvaluated = false
            evaluatedExpr = ""
            resultValue = null
        }
        val span = trailingOperandSpan(expr) ?: return
        val s = span.first
        val e = span.second
        val operand = expr.substring(s, e)
        val replacement = when (kind) {
            "square" -> "$operand²"
            "cube" -> "$operand³"
            "factorial" -> "$operand!"
            "reciprocal" -> "1/($operand)"
            "sqrt" -> "√($operand)"
            "cbrt" -> "∛($operand)"
            "yroot" -> "root($operand,"
            "expE" -> "e^($operand)"
            "exp10" -> "10^($operand)"
            "exp2" -> "2^($operand)"
            else -> operand
        }
        expr = expr.substring(0, s) + replacement + expr.substring(e)
    }

    fun pressPowY() {
        clearErrorIfNeeded()
        if (justEvaluated) {
            val v = resultValue?.number ?: 0.0
            expr = Fmt.resultForInsert(v)
            justEvaluated = false
            evaluatedExpr = ""
            resultValue = null
        }
        val span = trailingOperandSpan(expr) ?: return
        if (span.second == expr.length) expr += "^"
    }

    fun pressMemory(kind: String) {
        when (kind) {
            "mc" -> memory = 0.0
            "m+" -> memory += (currentValue()?.number ?: 0.0)
            "m-" -> memory -= (currentValue()?.number ?: 0.0)
            "mr" -> {
                clearErrorIfNeeded()
                beginFreshIfEvaluated()
                val s = Fmt.resultForInsert(memory)
                val token = trailingNumberToken()
                if (token != null) {
                    expr = expr.substring(0, expr.length - token.length) + s
                } else if (expr.isEmpty() || expr.last() in "+−×÷^(") {
                    expr += s
                } else {
                    expr += "×$s"
                }
            }
        }
    }

    fun pressClear(longPress: Boolean = false) {
        if (longPress) {
            clearAll()
            return
        }
        if (errorText != null || justEvaluated || expr.isEmpty()) {
            clearAll()
            return
        }
        val token = trailingNumberToken()
        if (token != null) {
            expr = expr.dropLast(token.length)
        } else {
            clearAll()
        }
    }

    fun pressBackspace() {
        if (errorText != null) {
            clearAll()
            return
        }
        if (justEvaluated) {
            expr = ""
            evaluatedExpr = ""
            justEvaluated = false
            resultValue = null
            customResult = null
            return
        }
        if (expr.isEmpty()) return
        val suffixes = listOf(
            "asin(", "acos(", "atan(", "sinh(", "cosh(", "tanh(", "asinh(", "acosh(", "atanh(",
            "sin(", "cos(", "tan(", "sqrt(", "cbrt(", "log10(", "log2(", "log(", "ln(", "abs(",
            "root(", "√(", "∛(", "e^(", "10^(", "2^(",
        )
        val suffix = suffixes.firstOrNull { expr.endsWith(it) }
        if (suffix != null) {
            expr = expr.dropLast(suffix.length)
        } else {
            expr = expr.dropLast(1)
        }
    }

    fun pressEquals() {
        if (errorText != null) {
            clearAll()
            return
        }
        // Repeat the last operation with the current result.
        if (justEvaluated || expr.isEmpty()) {
            val ctx = lastOp
            val base = resultValue?.number
            if (ctx != null && base != null) {
                val v = applyLastOp(base, ctx)
                if (v == null) {
                    errorText = "Error"
                    return
                }
                finishEquals(Fmt.calcDisplay(base) + " " + displayOp(ctx.op) + " " +
                        (if (ctx.percent) Fmt.calcDisplay(ctx.operand * 100) + "%" else Fmt.calcDisplay(ctx.operand)), v)
            }
            return
        }
        if (isPlainNumber(expr) && lastOp != null) {
            val n = expr.toDoubleOrNull()
            val ctx = lastOp!!
            if (n != null) {
                val v = applyLastOp(n, ctx)
                if (v == null) {
                    errorText = "Error"
                    return
                }
                finishEquals(expr + " " + displayOp(ctx.op) + " " +
                        (if (ctx.percent) Fmt.calcDisplay(ctx.operand * 100) + "%" else Fmt.calcDisplay(ctx.operand)), v)
                return
            }
        }
        // Hidden "easter egg": basic mode only, an exact custom formula shows its own content on "=".
        if (mode == CalcMode.Basic) {
            val norm = normalizeCustomFormula(expr)
            val hit = if (norm.isEmpty()) null else store.easterEggs.firstOrNull { normalizeCustomFormula(it.formula) == norm }
            if (hit != null) {
                errorText = null
                resultValue = null
                evaluatedExpr = expr
                customResult = hit.content
                justEvaluated = true
                lastOp = null
                store.addHistory(expr, hit.content, mode.ordinal)
                return
            }
        }
        val cleaned = trimForEvaluation(expr)
        if (cleaned.isEmpty()) {
            clearAll()
            return
        }
        try {
            val v = MathEngine.evaluate(cleaned, emptyMap(), degrees = !radians)
            val ctx = extractLastOp(cleaned)
            if (ctx != null) lastOp = ctx
            finishEquals(cleaned, v.number)
        } catch (e: Exception) {
            errorText = e.message ?: "Error"
        }
    }

    private fun finishEquals(historyExpr: String, value: Double) {
        if (!value.isFinite()) {
            errorText = "Error"
            return
        }
        errorText = null
        customResult = null
        resultValue = EvalValue(value)
        evaluatedExpr = historyExpr
        expr = Fmt.resultForInsert(value)
        justEvaluated = true
        store.addHistory(historyExpr, Fmt.calcDisplay(value), mode.ordinal)
    }

    fun loadHistoryEntry(entry: HistoryEntry) {
        clearAllForLoad()
        val eq = entry.expr.lastIndexOf('=')
        val left = (if (eq >= 0) entry.expr.substring(0, eq) else entry.expr).trim()
        val restored = MathEngine.evaluateOrNull(left, emptyMap(), degrees = !radians)
        if (restored != null && restored.unit == null) {
            evaluatedExpr = left
            resultValue = restored
            expr = Fmt.resultForInsert(restored.number)
            justEvaluated = true
        } else {
            expr = left
            justEvaluated = false
            evaluatedExpr = entry.expr
        }
    }

    private fun clearAllForLoad() {
        expr = ""
        justEvaluated = false
        evaluatedExpr = ""
        resultValue = null
        errorText = null
        lastOp = null
        customResult = null
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private fun displayOp(op: Char): String = when (op) {
        '*' -> "×"
        '/' -> "÷"
        '-' -> "−"
        else -> op.toString()
    }

    private fun applyLastOp(base: Double, ctx: LastOp): Double? {
        val r = when (ctx.op) {
            '+', '−', '-', '×', '*', '÷', '/', '^' -> {
                if (ctx.percent) {
                    when (ctx.op) {
                        '+' -> base + base * ctx.operand
                        '-', '−' -> base - base * ctx.operand
                        '×', '*' -> base * ctx.operand
                        '÷', '/' -> if (ctx.operand == 0.0) return null else base / ctx.operand
                        '^' -> base.pow(ctx.operand)
                        else -> return null
                    }
                } else {
                    when (ctx.op) {
                        '+' -> base + ctx.operand
                        '-', '−' -> base - ctx.operand
                        '×', '*' -> base * ctx.operand
                        '÷', '/' -> if (ctx.operand == 0.0) return null else base / ctx.operand
                        '^' -> base.pow(ctx.operand)
                        else -> return null
                    }
                }
            }
            else -> return null
        }
        return if (r.isFinite()) r else null
    }

    private fun extractLastOp(cleaned: String): LastOp? {
        var depth = 0
        var opIndex = -1
        for (i in cleaned.indices) {
            val c = cleaned[i]
            if (c == '(') depth++
            else if (c == ')') depth--
            if (depth != 0) continue
            if (c in "+−-×÷*/^") {
                if (c == '−' || c == '-') {
                    val prev = if (i > 0) cleaned[i - 1] else null
                    if (i == 0 || prev == null || prev in "+−-×÷*/^(") continue
                }
                if (c == '^' && i == 0) continue
                if (c == '^') continue // repeat of powers is uncommon; handled as plain evaluation
                opIndex = i
            }
        }
        if (opIndex <= 0) return null
        val rightText = cleaned.substring(opIndex + 1).trim()
        if (rightText.isEmpty()) return null
        val percent = rightText.endsWith("%")
        val rightEvalText = trimForEvaluation(if (percent) rightText.dropLast(1) else rightText)
        val rv = MathEngine.evaluateOrNull(rightEvalText, emptyMap(), degrees = !radians) ?: return null
        if (rv.unit != null) return null
        val operand = if (percent) rv.number / 100.0 else rv.number
        return LastOp(cleaned[opIndex], operand, percent)
    }

    private fun trimForPreview(s: String): String = trimInternal(s)

    private fun trimForEvaluation(s: String): String = trimInternal(s)

    private fun trimInternal(input: String): String {
        var s = input.trim()
        var end = s.length
        while (end > 0) {
            val c = s[end - 1]
            if (c == '+' || c == '-' || c == '*' || c == '/' || c == '^' ||
                c == '×' || c == '÷' || c == '−'
            ) {
                // Keep a leading unary minus
                if (end == 1) break
                end--
            } else if (c == '(') {
                var start = end - 1
                while (start > 0 && (s[start - 1].isLetter() || s[start - 1] == '√' || s[start - 1] == '∛')) start--
                end = start
            } else break
        }
        s = s.substring(0, end).trim()
        return s
    }

    private fun isPlainNumber(s: String): Boolean {
        if (s.isEmpty()) return false
        var i = 0
        if (s[0] == '−' || s[0] == '-') i = 1
        if (i >= s.length) return false
        var digits = 0
        var dot = false
        var exp = false
        while (i < s.length) {
            val c = s[i]
            when {
                c.isDigit() -> digits++
                c == '.' && !dot && !exp -> dot = true
                (c == 'E') && !exp && digits > 0 -> {
                    exp = true
                    if (i + 1 < s.length && (s[i + 1] == '-' || s[i + 1] == '+')) i++
                }
                else -> return false
            }
            i++
        }
        return digits > 0
    }

    private fun trailingNumberToken(): String? {
        val s = expr
        if (s.isEmpty()) return null
        var end = s.length
        var i = end
        var seenDigit = false
        // exponent part first
        while (i > 0) {
            val c = s[i - 1]
            if (c.isDigit()) { i--; seenDigit = true }
            else if (c == '.') { i-- }
            else if ((c == 'E') && seenDigit) i--
            else if ((c == '-' || c == '+') && i >= 2 && s[i - 2] == 'E') i--
            else break
        }
        if (!seenDigit) return null
        val token = s.substring(i, end)
        return token
    }

    /** Returns [start, end) of the last operand (number, constant, or parenthesized group). */
    private fun trailingOperandSpan(s: String): Pair<Int, Int>? {
        if (s.isEmpty()) return null
        var end = s.length
        // strip trailing postfix marks for the search
        while (end > 0 && (s[end - 1] == '!' || s[end - 1] == '%' || s[end - 1] == '²' || s[end - 1] == '³')) end--
        if (end == 0) return null
        val c = s[end - 1]
        if (c == ')') {
            var depth = 0
            var i = end - 1
            while (i >= 0) {
                if (s[i] == ')') depth++
                else if (s[i] == '(') {
                    depth--
                    if (depth == 0) break
                }
                i--
            }
            if (i < 0) return null
            var start = i
            while (start > 0 && s[start - 1].isLetter()) start--
            return start to s.length
        }
        if (c.isDigit() || c == '.') {
            var i = end
            while (i > 0) {
                val ch = s[i - 1]
                if (ch.isDigit() || ch == '.') i--
                else if (ch == 'E') i--
                else if ((ch == '-' || ch == '+') && i >= 2 && s[i - 2] == 'E') i--
                else break
            }
            return i to s.length
        }
        if (c == 'π' || c == 'e') return (end - 1) to s.length
        return null
    }
}


/** Normalizes a hand-typed egg formula so "12-9", "12−9" and "1 2 - 9" compare equal. */
fun normalizeCustomFormula(raw: String): String = raw
    .replace(" ", "")
    .replace("\u3000", "")
    .replace('*', '×')
    .replace('/', '÷')
    .replace('-', '−')
    .replace('＋', '+')
    .replace('－', '−')
