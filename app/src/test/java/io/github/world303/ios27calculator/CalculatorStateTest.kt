package io.github.world303.ios27calculator

import io.github.world303.ios27calculator.calc.CalcMode
import io.github.world303.ios27calculator.calc.CalcPersistence
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.calc.Units
import io.github.world303.ios27calculator.data.SettingsData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakePersistence(initial: SettingsData = SettingsData()) : CalcPersistence {
    override var settings: SettingsData = initial
    val history = ArrayList<Triple<String, String, Int>>()

    override fun updateSettings(transform: (SettingsData) -> SettingsData) {
        settings = transform(settings)
    }

    override fun addHistory(expr: String, result: String, mode: Int) {
        history.add(Triple(expr, result, mode))
    }
}

class CalculatorStateTest {
    private fun state(p: FakePersistence = FakePersistence()) = CalculatorState(p)

    private fun CalculatorState.type(text: String) {
        for (c in text) {
            when {
                c.isDigit() -> pressDigit(c)
                c == '.' -> pressDot()
                c == '+' -> pressOperator('+')
                c == '-' -> pressOperator('−')
                c == '*' -> pressOperator('×')
                c == '/' -> pressOperator('÷')
                c == '(' -> pressOpenParen()
                c == ')' -> pressCloseParen()
                c == '=' -> pressEquals()
                c == '%' -> pressPercent()
                else -> {}
            }
        }
    }

    @Test
    fun basicEvaluationAndRepeatEquals() {
        val p = FakePersistence()
        val s = state(p)
        assertEquals("0", s.mainDisplay)
        assertEquals("AC", s.clearLabel)
        s.type("7*8=")
        assertEquals("56", s.mainDisplay)
        assertEquals("7×8", s.subDisplay)
        assertEquals("AC", s.clearLabel)
        assertEquals(1, p.history.size)
        assertEquals("7×8", p.history[0].first)
        assertEquals("56", p.history[0].second)

        // Pressing = again repeats the last operation.
        s.pressEquals()
        assertEquals("448", s.mainDisplay)
        assertEquals("56 × 8", s.subDisplay)

        // A new number followed by = applies the last operation to it.
        s.pressDigit('1')
        s.pressDigit('0')
        s.pressEquals()
        assertEquals("80", s.mainDisplay)
    }

    @Test
    fun precedenceAndParentheses() {
        val s = state()
        s.type("2+3*4=")
        assertEquals("14", s.mainDisplay)
        s.pressClear(longPress = true)
        s.type("(2+3)*4=")
        assertEquals("20", s.mainDisplay)
    }

    @Test
    fun percentRules() {
        val p = FakePersistence()
        val s = state(p)
        s.type("100+15%=")
        assertEquals("115", s.mainDisplay)
        s.pressEquals()
        assertEquals("132.25", s.mainDisplay)
        s.pressClear(longPress = true)
        s.type("50*20%=")
        assertEquals("10", s.mainDisplay)
        s.pressClear(longPress = true)
        s.type("200-25%=")
        assertEquals("150", s.mainDisplay)
    }

    @Test
    fun clearAndBackspace() {
        val s = state()
        s.type("123")
        assertEquals("C", s.clearLabel)
        s.pressBackspace()
        assertEquals("12", s.mainDisplay)
        s.pressClear()
        assertEquals("0", s.mainDisplay)
        assertEquals("AC", s.clearLabel)

        s.type("12+34")
        s.pressClear() // clears the last entered number only
        assertEquals("12+", s.mainDisplay)
        assertEquals("C", s.clearLabel)
        s.pressClear(longPress = true)
        assertEquals("0", s.mainDisplay)
    }

    @Test
    fun signToggleAndDecimalHandling() {
        val s = state()
        s.type("5")
        s.pressToggleSign()
        assertEquals("−5", s.mainDisplay)
        s.pressToggleSign()
        assertEquals("5", s.mainDisplay)
        s.pressDot()
        s.type("5")
        assertEquals("5.5", s.mainDisplay)
        s.pressDot() // ignored: already has a decimal point
        assertEquals("5.5", s.mainDisplay)
        // Leading zeros collapse.
        s.pressClear(longPress = true)
        s.type("005")
        assertEquals("5", s.mainDisplay)
    }

    @Test
    fun operatorsAfterEqualsAndErrorState() {
        val s = state()
        s.type("6+4=")
        assertEquals("10", s.mainDisplay)
        s.pressOperator('×')
        assertEquals("10×", s.mainDisplay)
        s.type("3=")
        assertEquals("30", s.mainDisplay)

        s.pressClear(longPress = true)
        s.type("5/0=")
        assertEquals("Error", s.mainDisplay)
        s.pressDigit('7')
        assertEquals("7", s.mainDisplay)
    }

    @Test
    fun scientificFunctionsAndAngleMode() {
        val p = FakePersistence()
        val s = state(p)
        s.selectMode(CalcMode.Scientific)
        s.pressFunction("sin")
        s.type("30=")
        assertEquals("0.5", s.mainDisplay)

        s.pressClear(longPress = true)
        s.type("5")
        s.pressPostfix("factorial")
        s.pressEquals()
        assertEquals("120", s.mainDisplay)

        s.pressClear(longPress = true)
        s.type("12")
        s.pressPostfix("square")
        s.pressEquals()
        assertEquals("144", s.mainDisplay)

        s.pressClear(longPress = true)
        s.pressFunction("sin")
        s.pressConstant("π")
        s.pressOperator('÷')
        s.type("2=")
        // Degrees by default: sin(π/2°) is not 1.
        assertTrue(s.mainDisplay != "1")

        s.toggleAngle() // radians
        assertTrue(p.settings.radians)
        s.pressClear(longPress = true)
        s.pressFunction("sin")
        s.pressConstant("π")
        s.pressOperator('÷')
        s.type("2=")
        assertEquals("1", s.mainDisplay)
    }

    @Test
    fun scientificNotationEntry() {
        val s = state()
        s.selectMode(CalcMode.Scientific)
        s.type("1.2")
        s.pressEE()
        s.type("3=")
        assertEquals("1,200", s.mainDisplay)
    }

    @Test
    fun memoryOperations() {
        val s = state()
        s.selectMode(CalcMode.Scientific)
        s.type("5")
        s.pressMemory("m+")
        s.pressClear(longPress = true)
        s.type("3")
        s.pressMemory("m+")
        s.pressMemory("mr")
        assertEquals("8", s.mainDisplay)
        s.pressMemory("mc")
        s.pressClear(longPress = true)
        s.pressMemory("mr")
        assertEquals("0", s.mainDisplay)
    }

    @Test
    fun historyRestoresExpressionAndResult() {
        val p = FakePersistence()
        val s = state(p)
        s.type("12*3=")
        val entry = io.github.world303.ios27calculator.data.HistoryEntry("id", p.history[0].first, p.history[0].second, 0L, 0)
        s.pressClear(longPress = true)
        s.loadHistoryEntry(entry)
        assertEquals("36", s.mainDisplay)
        assertEquals("12×3", s.subDisplay)
        s.pressDigit('2') // starts a fresh entry after a result
        assertEquals("2", s.mainDisplay)
    }

    @Test
    fun modeIsRememberedAcrossRestarts() {
        val p = FakePersistence()
        val s1 = state(p)
        assertEquals(CalcMode.Basic, s1.mode)
        s1.type("9+1=")
        s1.selectMode(CalcMode.Scientific)
        assertEquals(CalcMode.Scientific, s1.mode)
        assertEquals(CalcMode.Scientific.ordinal, p.settings.lastMode)
        // Switching mode keeps the current value.
        assertEquals("10", s1.mainDisplay)

        val s2 = CalculatorState(p)
        assertEquals(CalcMode.Scientific, s2.mode)

        // Convert is not remembered: reopening restores the last Basic/Scientific mode.
        s1.selectMode(CalcMode.Convert)
        assertEquals(CalcMode.Convert, s1.mode)
        val s3 = CalculatorState(p)
        assertEquals(CalcMode.Scientific, s3.mode)
        assertEquals("0", s2.mainDisplay) // a fresh state starts with an empty display
    }

    @Test
    fun lastInputIsRestoredAfterReopen() {
        val p = FakePersistence()
        val s1 = state(p)
        s1.type("12+7=")
        assertEquals("19", s1.mainDisplay)
        val snap = s1.sessionSnapshot()

        // Reopening the app restores the last expression/result ...
        val s2 = CalculatorState(p, snap)
        assertEquals("19", s2.mainDisplay)
        assertEquals("12+7", s2.subDisplay)
        // ... and the repeat-equals context survives.
        s2.pressEquals()
        assertEquals("26", s2.mainDisplay)

        // While typing (not yet evaluated) the typed expression is restored as well.
        val s3 = state(p)
        s3.type("123")
        val s4 = CalculatorState(p, s3.sessionSnapshot())
        assertEquals("123", s4.mainDisplay)
        // Clearing resets what is remembered.
        s4.clearAll()
        val s5 = CalculatorState(p, s4.sessionSnapshot())
        assertEquals("0", s5.mainDisplay)
    }

    @Test
    fun convertModeAndUnitPersistence() {
        val p = FakePersistence()
        val s = state(p)
        s.selectMode(CalcMode.Convert)
        s.type("1000")
        val ft = s.convertResult()
        assertNotNull(ft)
        assertEquals(3280.839895, ft!!.number, 1e-3)

        s.chooseConvertTo(Units.findUnit("length", "km")!!)
        assertEquals(1.0, s.convertResult()!!.number, 1e-9)
        assertEquals("length|km", p.settings.convertToId)

        s.swapConvertUnits()
        assertEquals("km", s.convertFrom.unit.id)
        assertEquals("m", s.convertTo.unit.id)
        assertEquals(1_000_000.0, s.convertResult()!!.number, 1e-6)

        // Currency conversion uses the rate table.
        s.pressClear(longPress = true)
        s.chooseConvertFrom(Units.findUnit("currency", "USD")!!)
        s.chooseConvertTo(Units.findUnit("currency", "CNY")!!)
        s.type("100")
        val cny = s.convertResult()!!.number
        assertTrue(cny > 500.0)

        // Units survive a restart.
        val s2 = CalculatorState(p)
        assertEquals("currency", s2.convertFrom.categoryId)
        assertEquals("USD", s2.convertFrom.unit.id)
        assertEquals("CNY", s2.convertTo.unit.id)
    }

    @Test
    fun randProducesValueInRange() {
        val s = state()
        s.selectMode(CalcMode.Scientific)
        s.pressRand()
        val v = s.currentValue()
        assertNotNull(v)
        assertTrue(v!!.number >= 0.0 && v.number < 1.0)
    }

    @Test
    fun convertKeepsUnitsCompatibleAcrossCategories() {
        val p = FakePersistence()
        val s = state(p)
        s.selectMode(CalcMode.Convert)
        s.type("100")

        // Switching FROM to currency also moves TO to a currency unit (no crash, real value).
        s.chooseConvertFrom(Units.findUnit("currency", "USD")!!)
        assertEquals("currency", s.convertTo.categoryId)
        assertTrue(s.convertFrom.categoryId == s.convertTo.categoryId)
        val usdToX = s.convertResult()
        assertNotNull(usdToX)
        assertTrue(usdToX!!.number > 0.0)

        // Switching TO to temperature makes FROM temperature too.
        s.chooseConvertTo(Units.findUnit("temperature", "°F")!!)
        assertEquals("temperature", s.convertFrom.categoryId)
        assertEquals("°C", s.convertFrom.unit.id)
        assertEquals(212.0, s.convertResult()!!.number, 1e-6)

        // Picking the same unit as the other side swaps instead of producing x -> x.
        val a = s.convertFrom
        val b = s.convertTo
        s.chooseConvertTo(a)
        assertEquals(a.unit.id, s.convertTo.unit.id)
        assertTrue(s.convertFrom.unit.id != s.convertTo.unit.id)

        // A persisted mismatched pair is repaired on restart.
        val broken = FakePersistence(SettingsData(convertFromId = "currency|USD", convertToId = "length|ft"))
        val s2 = CalculatorState(broken)
        assertEquals("currency", s2.convertTo.categoryId)
        assertTrue(s2.convertResult() != null || s2.currentValue() == null)
    }

    @Test
    fun fuelAndForceConversions() {
        val s = state()
        s.selectMode(CalcMode.Convert)
        s.chooseConvertFrom(Units.findUnit("fuel", "L/100km")!!)
        assertEquals("fuel", s.convertTo.categoryId)
        s.type("5")
        // 5 L/100km = 235.214583 / 5 mpg
        val mpg = Units.convert(5.0, Units.findUnit("fuel", "L/100km")!!, Units.findUnit("fuel", "mpg")!!)
        assertEquals(47.0429166, mpg, 1e-4)
        // Round trip through km/L
        val kml = Units.convert(5.0, Units.findUnit("fuel", "L/100km")!!, Units.findUnit("fuel", "km/L")!!)
        assertEquals(20.0, kml, 1e-9)
        assertEquals(5.0, Units.convert(20.0, Units.findUnit("fuel", "km/L")!!, Units.findUnit("fuel", "L/100km")!!), 1e-9)

        assertEquals(9.80665, Units.convert(1.0, Units.findUnit("force", "kgf")!!, Units.findUnit("force", "N")!!), 1e-9)
        assertEquals(4.4482216152605, Units.convert(1.0, Units.findUnit("force", "lbf")!!, Units.findUnit("force", "N")!!), 1e-9)
    }

    @Test
    fun convertCanTypeIntoEitherField() {
        val s = state()
        s.selectMode(CalcMode.Convert)
        s.chooseConvertFrom(Units.findUnit("length", "m")!!)
        s.chooseConvertTo(Units.findUnit("length", "ft")!!)
        s.type("10")
        assertEquals("m", s.convertFrom.unit.id)
        assertEquals(32.808, s.convertResult()!!.number, 0.01)

        // Tap the bottom (to) field and type: it becomes the input and converts upward.
        s.focusConvertField(1)
        assertEquals("0", s.mainDisplay)
        s.type("100")
        assertEquals("ft", s.convertTo.unit.id)
        assertEquals(30.48, s.convertResult()!!.number, 0.001)
        // Tapping the same field again keeps the value.
        s.focusConvertField(1)
        assertEquals("100", s.mainDisplay)
        // Switching back clears and starts fresh in the top field.
        s.focusConvertField(0)
        assertEquals("0", s.mainDisplay)
    }

}
