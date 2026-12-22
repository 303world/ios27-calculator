package io.github.world303.ios27calculator

import io.github.world303.ios27calculator.calc.Currency
import io.github.world303.ios27calculator.calc.EvalValue
import io.github.world303.ios27calculator.calc.Fmt
import io.github.world303.ios27calculator.calc.MathEngine
import io.github.world303.ios27calculator.calc.Units
import io.github.world303.ios27calculator.notes.NotesEngine
import io.github.world303.ios27calculator.data.NoteData
import io.github.world303.ios27calculator.data.NoteLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEngineTest {
    private fun eval(e: String, env: Map<String, EvalValue> = emptyMap(), deg: Boolean = false) =
        MathEngine.evaluate(e, env, deg)

    @Test
    fun basicArithmetic() {
        assertEquals(0.7734, eval("38670÷50,000").number, 1e-9)
        assertEquals(7.0, eval("1+2×3").number, 1e-9)
        assertEquals(9.0, eval("(1+2)×3").number, 1e-9)
        assertEquals(14.0, eval("2+3×4").number, 1e-9)
        assertEquals(512.0, eval("2^3^2").number, 1e-9)
        assertEquals(-4.0, eval("-2^2").number, 1e-9)
        assertEquals(0.5, eval("1÷2").number, 1e-9)
    }

    @Test
    fun percentSemantics() {
        assertEquals(115.0, eval("100+15%").number, 1e-9)
        assertEquals(85.0, eval("100−15%").number, 1e-9)
        assertEquals(20.0, eval("200×10%").number, 1e-9)
        assertEquals(0.15, eval("15%").number, 1e-9)
    }

    @Test
    fun functionsAndConstants() {
        assertEquals(0.5, eval("sin(30)", deg = true).number, 1e-9)
        assertEquals(0.0, eval("sin(π)").number, 1e-9)
        assertEquals(120.0, eval("5!").number, 1e-9)
        assertEquals(3.0, eval("√(9)").number, 1e-9)
        assertEquals(2.0, eval("∛8").number, 1e-9)
        assertEquals(2.0, eval("root(8,3)").number, 1e-9)
        assertEquals(1000.0, eval("10³").number, 1e-9)
        assertEquals(1.0, eval("ln(e)").number, 1e-9)
        assertEquals(3.0, eval("log(1000)").number, 1e-9)
    }

    @Test
    fun variablesAndImplicitMultiplication() {
        val env = mapOf(
            "Airfare" to EvalValue(600.0),
            "Days" to EvalValue(6.0),
            "a" to EvalValue(3.0),
            "t" to EvalValue(2.0),
        )
        assertEquals(1200.0, eval("Airfare×2", env).number, 1e-9)
        assertEquals(6.0, eval("at", env).number, 1e-9)
        assertEquals(0.0, eval("2π−2pi").number, 1e-9)
        assertEquals(1.0, eval("2sin(30)", deg = true).number, 1e-9)
    }

    @Test
    fun units() {
        val feet = eval("50 m in feet")
        assertEquals(164.0419947, feet.number, 1e-4)
        assertEquals("ft", feet.unit?.unit?.id)

        val temp = eval("100 °C in °F")
        assertEquals(212.0, temp.number, 1e-6)

        val sum = eval("42 meters + 143 feet")
        assertEquals("m", sum.unit?.unit?.id)
        assertEquals(42.0 + 143 * 0.3048, sum.number, 1e-6)
    }

    @Test
    fun currencyFormatting() {
        val ref = Currency.unitFor("USD")!!
        val env = mapOf("Days" to EvalValue(6.0))
        val v = eval("\$223 × Days", env)
        assertNotNull(v.unit)
        assertEquals(1338.0, v.number, 1e-9)
        assertEquals("\$1,338.00", Fmt.formatValue(v))
        assertEquals("\$600", Fmt.formatValue(EvalValue(600.0, ref)))
        val cny = eval("\$100 in CNY")
        assertTrue(cny.number > 500)
    }

    @Test
    fun numberFormatting() {
        assertEquals("1,338", Fmt.formatPlain(1338.0))
        assertEquals("0.6666666667", Fmt.formatPlain(2.0 / 3.0))
        assertEquals("0.3", Fmt.formatPlain(0.1 + 0.2))
        assertEquals("1,234,567.89", Fmt.formatPlain(1234567.89))
        assertEquals("38,670÷50,000", Fmt.groupExpression("38670÷50000"))
    }

    @Test
    fun notesDeclarationsAndGraphDetection() {
        val note = NoteData(
            id = "n",
            title = "",
            lines = listOf(
                NoteLine("1", "Airfare = \$600"),
                NoteLine("2", "Days = 6"),
                NoteLine("3", "Lodging = \$223 × Days"),
                NoteLine("4", "Total = 10 + 5"),
                NoteLine("5", "Y = 0.5x + 1"),
                NoteLine("6", "z = sin(xy/10)"),
            ),
        )
        val analysis = NotesEngine.analyze(note)
        val e = analysis.evals
        assertEquals("\$600", e[0].resultText)
        assertTrue(!e[0].appended)
        assertEquals("6", e[1].resultText)
        assertEquals("\$1,338.00", e[2].resultText)
        assertTrue(e[2].appended)
        assertEquals("15", e[3].resultText)
        assertEquals(2, e[4].graphPlan?.dim)
        assertEquals("x", e[4].graphPlan?.xVar)
        assertEquals("Y", e[4].graphPlan?.yVar)
        assertEquals(3, e[5].graphPlan?.dim)
    }

    @Test
    fun graphEvaluation() {
        val note = NoteData(
            id = "g",
            lines = listOf(
                NoteLine("1", "N = 100"),
                NoteLine("2", "Y = N(1/2)^(x/5)"),
                NoteLine("3", "z = sin(xy/10)"),
            ),
        )
        val a = NotesEngine.analyze(note)
        val p = a.evals[1].graphPlan!!
        assertEquals(2, p.dim)
        assertEquals("x", p.xVar)
        assertEquals("Y", p.yVar)
        val env = a.envBefore[1]
        assertEquals(100.0, NotesEngine.evalGraph2D("N(1/2)^(x/5)", env, "x", 0.0)!!, 1e-9)
        assertEquals(50.0, NotesEngine.evalGraph2D("N(1/2)^(x/5)", env, "x", 5.0)!!, 1e-9)
        val p3 = a.evals[2].graphPlan!!
        assertEquals(3, p3.dim)
        assertEquals(0.0, NotesEngine.evalGraph3D("sin(xy/10)", a.envBefore[2], p3.x3Var!!, p3.y3Var!!, 1.0, 0.0)!!, 1e-9)
        assertEquals(kotlin.math.sin(1.0), NotesEngine.evalGraph3D("sin(xy/10)", a.envBefore[2], p3.x3Var!!, p3.y3Var!!, 5.0, 2.0)!!, 1e-9)
    }

    @Test
    fun precisionEdgeCases() {
        // Regression guard after auditing the MIUI Calculator engine (exact rationals/reals):
        // our iPhone-style double engine must not expose binary floating-point artifacts.
        fun fmt(expr: String, deg: Boolean = false) = Fmt.formatPlain(eval(expr, deg = deg).number)
        assertEquals("0.3", fmt("0.1+0.2"))
        assertEquals("435", fmt("4.35×100"))
        assertEquals("100.5", fmt("1.005×100"))
        assertEquals("29", fmt("0.29×100"))
        assertEquals("1.21", fmt("1.1×1.1"))
        assertEquals("0.02", fmt("0.1×0.2"))
        assertEquals("0.3333333333", fmt("1÷3"))
        assertEquals("0.6666666667", fmt("2÷3"))
        assertEquals("1", fmt("1÷3×3"))
        assertEquals("1.4142135624", fmt("√(2)"))
        assertEquals("1.551121004E+25", fmt("25!"))
        assertEquals("1.633123935E+16", fmt("tan(90)", deg = true))
        assertEquals("0.5", fmt("sin(30)", deg = true))
        assertEquals("1,234,567,890", fmt("1234567.89×1000"))
        assertEquals("1E-12", fmt("0.000001×0.000001"))
        assertTrue(MathEngine.evaluateOrNull("1÷0") == null)
        assertTrue(MathEngine.evaluateOrNull("0÷0") == null)
        assertTrue(MathEngine.evaluateOrNull("171!") == null)
    }

    @Test
    fun noteUnitsAndFullWidthInput() {
        val note = NoteData(
            id = "u",
            lines = listOf(
                NoteLine("1", "50 m in feet"),
                NoteLine("2", "total = 100＋5"),
                NoteLine("3", "days ＝ 6"),
                NoteLine("4", "total × days"),
            ),
        )
        val a = NotesEngine.analyze(note)
        val v = a.evals[0].resultValue!!
        assertEquals("ft", v.unit?.unit?.id)
        assertEquals(164.0419947, v.number, 1e-4)
        assertEquals("105", a.evals[1].resultText)
        assertEquals("6", a.evals[2].resultText)
        assertEquals("630", a.evals[3].resultText)
    }
}
