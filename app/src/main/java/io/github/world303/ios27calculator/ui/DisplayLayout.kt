package io.github.world303.ios27calculator.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/** Result of fitting a display string into the available width. */
internal data class DisplayLayoutResult(
    val text: String,
    val fontSizeSp: Float,
    val wrapped: Boolean,
)

private enum class AtomKind { VALUE, FUNC_OPEN, OPEN, CLOSE, OP }

private data class Atom(val text: String, val kind: AtomKind)

/**
 * Splits a calculator expression into atoms that must never be torn apart when wrapping:
 * numbers keep their thousands separators / decimal point / exponent, function names keep
 * their opening parenthesis, constants (π, e, √) stay whole.
 */
private fun tokenizeDisplay(s: String): List<Atom> {
    val out = ArrayList<Atom>()
    var i = 0
    val n = s.length
    while (i < n) {
        val c = s[i]
        when {
            c.isDigit() || c == '.' || c == ',' -> {
                var j = i
                while (j < n && (s[j].isDigit() || s[j] == '.' || s[j] == ',')) j++
                // Exponent: e / E followed by optional sign then digits (1.2e+18, 5e19).
                if (j < n && (s[j] == 'e' || s[j] == 'E')) {
                    var k = j + 1
                    if (k < n && (s[k] == '+' || s[k] == '-' || s[k] == '−')) k++
                    if (k < n && s[k].isDigit()) {
                        while (k < n && s[k].isDigit()) k++
                        j = k
                    }
                }
                out += Atom(s.substring(i, j), AtomKind.VALUE)
                i = j
            }
            c.isLetter() || c == 'π' || c == '√' || c == '∞' -> {
                var j = i
                while (j < n && (s[j].isLetter() || s[j] == 'π' || s[j] == '√' || s[j] == '∞')) j++
                var open = false
                if (j < n && s[j] == '(') {
                    j++
                    open = true
                }
                out += Atom(s.substring(i, j), if (open) AtomKind.FUNC_OPEN else AtomKind.VALUE)
                i = j
            }
            c == '(' -> {
                out += Atom("(", AtomKind.OPEN)
                i++
            }
            c == ')' -> {
                out += Atom(")", AtomKind.CLOSE)
                i++
            }
            c == '+' || c == '-' || c == '−' || c == '×' || c == '÷' || c == '*' || c == '/' ||
                c == '^' || c == '=' || c == '%' -> {
                out += Atom(c.toString(), AtomKind.OP)
                i++
            }
            else -> {
                // Spaces / exponents like ²: glue to the previous atom so they never wrap alone.
                if (out.isNotEmpty()) {
                    val last = out.removeAt(out.size - 1)
                    out += last.copy(text = last.text + c)
                } else {
                    out += Atom(c.toString(), AtomKind.VALUE)
                }
                i++
            }
        }
    }
    return out
}

/**
 * Groups atoms into unbreakable chunks. A new line may only start before a binary operator,
 * so operators open the next line (MIUI style) and never sit at the end of a line; a chunk
 * never splits a number or a function call head.
 */
private fun buildGroups(atoms: List<Atom>): List<String> {
    val groups = ArrayList<StringBuilder>()
    var lastKind: AtomKind? = null
    for (a in atoms) {
        val breakBefore = a.kind == AtomKind.OP && lastKind != null && lastKind != AtomKind.OP
        if (groups.isEmpty() || breakBefore) groups += StringBuilder() else { /* append */ }
        groups.last().append(a.text)
        lastKind = a.kind
    }
    return groups.map { it.toString() }
}

/**
 * Fits [text] into [availPx]:
 *  1) whole text on one line at [startSp];
 *  2) otherwise shrink smoothly down to [minSp] (like iPhone);
 *  3) still too wide -> wrap between operands at [minSp] (shrinking further only if a single
 *     unbreakable chunk would not fit, never below [floorSp]).
 */
internal fun layoutDisplay(
    text: String,
    measurer: TextMeasurer,
    style: TextStyle,
    startSp: Float,
    minSp: Float,
    floorSp: Float,
    availPx: Int,
): DisplayLayoutResult {
    if (text.isEmpty()) return DisplayLayoutResult(text, startSp, false)
    fun measure(t: String, sp: Float): Int {
        if (t.isEmpty()) return 0
        return measurer.measure(
            text = AnnotatedString(t),
            style = style.copy(fontSize = sp.sp),
            maxLines = 1,
            softWrap = false,
        ).size.width
    }
    val full = measure(text, startSp)
    if (full <= availPx) return DisplayLayoutResult(text, startSp, false)
    val scaled = startSp * availPx / full
    if (scaled >= minSp) return DisplayLayoutResult(text, scaled, false)

    val groups = buildGroups(tokenizeDisplay(text))
    if (groups.size <= 1) return DisplayLayoutResult(text, (minSp).coerceAtLeast(floorSp), false)
    val widthsAtStart = groups.map { measure(it, startSp).coerceAtLeast(1) }
    val widestAtStart = widthsAtStart.max()
    var sp = minSp
    val widestAtMin = widestAtStart.toFloat() * minSp / startSp
    if (widestAtMin > availPx) {
        sp = (startSp * availPx / widestAtStart).coerceIn(floorSp, minSp)
    }
    val sb = StringBuilder()
    var lineW = 0f
    for ((idx, g) in groups.withIndex()) {
        val w = widthsAtStart[idx].toFloat() * sp / startSp
        if (lineW > 0f && lineW + w > availPx) {
            sb.append('\n')
            lineW = 0f
        }
        sb.append(g)
        lineW += w
    }
    return DisplayLayoutResult(sb.toString(), sp, true)
}
