package io.github.world303.ios27calculator.calc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** One unit inside a category. Base value = value * factor + offset. */
data class UnitDef(
    val id: String,
    val en: String,
    val zh: String,
    val factor: Double,
    val offset: Double = 0.0,
    val aliases: List<String> = emptyList(),
    val currency: Boolean = false,
    /** Reciprocal relation (fuel economy): base = factor / value, like mpg <-> L/100km. */
    val inverse: Boolean = false,
) {
    fun toBase(value: Double): Double = when {
        inverse -> if (value == 0.0) Double.POSITIVE_INFINITY else factor / value
        else -> value * factor + offset
    }
    fun fromBase(base: Double): Double = when {
        inverse -> if (base == 0.0) Double.POSITIVE_INFINITY else factor / base
        else -> (base - offset) / factor
    }
    fun name(chinese: Boolean): String = if (chinese) zh else en
}

data class UnitCategory(
    val id: String,
    val en: String,
    val zh: String,
    val units: List<UnitDef>,
) {
    fun name(chinese: Boolean): String = if (chinese) zh else en
}

data class UnitRef(val categoryId: String, val unit: UnitDef)

object Units {
    val isZh: Boolean get() = Locale.getDefault().language == "zh"

    private fun u(id: String, en: String, zh: String, factor: Double, vararg aliases: String, offset: Double = 0.0) =
        UnitDef(id, en, zh, factor, offset, aliases.toList())

    val length = UnitCategory(
        "length", "Length", "长度", listOf(
            u("m", "Meters", "米", 1.0, "meter", "meters", "metre", "metres"),
            u("km", "Kilometers", "千米", 1000.0, "kilometer", "kilometers", "kilometre", "kilometres"),
            u("cm", "Centimeters", "厘米", 0.01, "centimeter", "centimeters"),
            u("mm", "Millimeters", "毫米", 0.001, "millimeter", "millimeters"),
            u("µm", "Micrometers", "微米", 1e-6, "um", "micrometer", "micrometers", "micron", "microns"),
            u("nm", "Nanometers", "纳米", 1e-9, "nanometer", "nanometers"),
            u("mi", "Miles", "英里", 1609.344, "mile", "miles"),
            u("yd", "Yards", "码", 0.9144, "yard", "yards"),
            u("ft", "Feet", "英尺", 0.3048, "foot", "feet"),
            u("in", "Inches", "英寸", 0.0254, "inch", "inches"),
            u("nmi", "Nautical Miles", "海里", 1852.0, "nauticalmile", "nauticalmiles", "NM"),
            u("ly", "Lightyears", "光年", 9.4607304725808e15, "lightyear", "lightyears", "light-year", "light-years"),
            u("AU", "Astronomical Units", "天文单位", 1.495978707e11, "au", "astronomicalunit", "astronomicalunits"),
        )
    )

    val area = UnitCategory(
        "area", "Area", "面积", listOf(
            u("m²", "Square Meters", "平方米", 1.0, "m2", "sqm", "squaremeter", "squaremeters"),
            u("km²", "Square Kilometers", "平方千米", 1e6, "km2", "sqkm", "squarekilometer", "squarekilometers"),
            u("cm²", "Square Centimeters", "平方厘米", 1e-4, "cm2", "sqcm", "squarecentimeter", "squarecentimeters"),
            u("mm²", "Square Millimeters", "平方毫米", 1e-6, "mm2", "sqmm"),
            u("ha", "Hectares", "公顷", 10000.0, "hectare", "hectares"),
            u("a", "Ares", "公亩", 100.0, "are", "ares"),
            u("acre", "Acres", "英亩", 4046.8564224, "acres"),
            u("ft²", "Square Feet", "平方英尺", 0.09290304, "ft2", "sqft", "squarefoot", "squarefeet"),
            u("in²", "Square Inches", "平方英寸", 0.00064516, "in2", "sqin", "squareinch", "squareinches"),
            u("yd²", "Square Yards", "平方码", 0.83612736, "yd2", "sqyd", "squareyard", "squareyards"),
            u("mi²", "Square Miles", "平方英里", 2589988.110336, "mi2", "sqmi", "squaremile", "squaremiles"),
        )
    )

    val volume = UnitCategory(
        "volume", "Volume", "体积", listOf(
            u("L", "Liters", "升", 1.0, "l", "liter", "liters", "litre", "litres"),
            u("mL", "Milliliters", "毫升", 0.001, "ml", "milliliter", "milliliters", "millilitre", "millilitres"),
            u("m³", "Cubic Meters", "立方米", 1000.0, "m3", "cubicmeter", "cubicmeters"),
            u("cm³", "Cubic Centimeters", "立方厘米", 0.001, "cm3", "cc", "cubiccentimeter", "cubiccentimeters"),
            u("mm³", "Cubic Millimeters", "立方毫米", 1e-6, "mm3"),
            u("gal", "Gallons (US)", "加仑（美制）", 3.785411784, "gallon", "gallons", "galus", "usgal"),
            u("galUK", "Gallons (UK)", "加仑（英制）", 4.54609, "galuk", "imperialgallon", "imperialgallons"),
            u("qt", "Quarts (US)", "夸脱（美制）", 0.946352946, "quart", "quarts"),
            u("pt", "Pints (US)", "品脱（美制）", 0.473176473, "pint", "pints"),
            u("cup", "Cups (US)", "杯（美制）", 0.2365882365, "cups"),
            u("floz", "Fluid Ounces (US)", "液量盎司（美制）", 0.0295735295625, "fl oz", "fluidounce", "fluidounces"),
            u("tbsp", "Tablespoons", "汤匙", 0.01478676478125, "tablespoon", "tablespoons"),
            u("tsp", "Teaspoons", "茶匙", 0.00492892159375, "teaspoon", "teaspoons"),
            u("ft³", "Cubic Feet", "立方英尺", 28.316846592, "ft3", "cubicfoot", "cubicfeet"),
            u("in³", "Cubic Inches", "立方英寸", 0.016387064, "in3", "cubicinch", "cubicinches"),
        )
    )

    val mass = UnitCategory(
        "mass", "Weight", "重量", listOf(
            u("kg", "Kilograms", "千克", 1.0, "kilogram", "kilograms", "kilo", "kilos"),
            u("g", "Grams", "克", 0.001, "gram", "grams"),
            u("mg", "Milligrams", "毫克", 1e-6, "milligram", "milligrams"),
            u("µg", "Micrograms", "微克", 1e-9, "ug", "microgram", "micrograms"),
            u("t", "Metric Tons", "公吨", 1000.0, "tonne", "tonnes", "metrictons", "metricton"),
            u("lb", "Pounds", "磅", 0.45359237, "pound", "pounds", "lbs"),
            u("oz", "Ounces", "盎司", 0.028349523125, "ounce", "ounces"),
            u("st", "Stone", "英石", 6.35029318, "stones"),
            u("tonUS", "Tons (US)", "短吨（美制）", 907.18474, "shortton", "shorttons", "uston"),
            u("tonUK", "Tons (UK)", "长吨（英制）", 1016.0469088, "longton", "longtons", "ukton", "imperialton"),
            u("ct", "Carats", "克拉", 0.0002, "carat", "carats"),
        )
    )

    val temperature = UnitCategory(
        "temperature", "Temperature", "温度", listOf(
            u("°C", "Celsius", "摄氏度", 1.0, "C", "celsius", "℃"),
            u("°F", "Fahrenheit", "华氏度", 5.0 / 9.0, "F", "fahrenheit", "℉", offset = -160.0 / 9.0),
            u("K", "Kelvin", "开尔文", 1.0, "kelvin", offset = -273.15),
            u("°R", "Rankine", "兰氏度", 5.0 / 9.0, "R", "rankine", offset = -273.15),
        )
    )

    val speed = UnitCategory(
        "speed", "Speed", "速度", listOf(
            u("m/s", "Meters per Second", "米/秒", 1.0, "mps", "meterspersecond"),
            u("km/h", "Kilometers per Hour", "千米/时", 1.0 / 3.6, "kmh", "kph", "kilometersperhour"),
            u("mph", "Miles per Hour", "英里/时", 0.44704, "mi/h", "milesperhour"),
            u("kn", "Knots", "节", 0.5144444444, "kt", "knot"),
            u("ft/s", "Feet per Second", "英尺/秒", 0.3048, "fps", "feetpersecond"),
            u("yd/s", "Yards per Second", "码/秒", 0.9144),
            u("Mach", "Mach", "马赫", 340.29, "mach"),
        )
    )

    val time = UnitCategory(
        "time", "Time", "时间", listOf(
            u("s", "Seconds", "秒", 1.0, "sec", "second", "seconds"),
            u("ms", "Milliseconds", "毫秒", 0.001, "millisecond", "milliseconds"),
            u("µs", "Microseconds", "微秒", 1e-6, "us", "microsecond", "microseconds"),
            u("ns", "Nanoseconds", "纳秒", 1e-9, "nanosecond", "nanoseconds"),
            u("min", "Minutes", "分钟", 60.0, "minute", "minutes"),
            u("h", "Hours", "小时", 3600.0, "hr", "hrs", "hour", "hours"),
            u("day", "Days", "天", 86400.0, "days"),
            u("week", "Weeks", "周", 604800.0, "weeks"),
            u("month", "Months", "个月", 2629746.0, "months"),
            u("year", "Years", "年", 31556952.0, "years", "yr", "yrs"),
        )
    )

    val pressure = UnitCategory(
        "pressure", "Pressure", "压力", listOf(
            u("Pa", "Pascals", "帕斯卡", 1.0, "pascal", "pascals"),
            u("kPa", "Kilopascals", "千帕", 1000.0, "kilopascal", "kilopascals"),
            u("MPa", "Megapascals", "兆帕", 1e6, "megapascal", "megapascals"),
            u("bar", "Bars", "巴", 100000.0, "bars"),
            u("mbar", "Millibars", "毫巴", 100.0, "millibar", "millibars", "hPa", "hectopascal"),
            u("psi", "Pounds per Square Inch", "磅/平方英寸", 6894.757293168, "poundspersquareinch"),
            u("atm", "Atmospheres", "标准大气压", 101325.0, "atmosphere", "atmospheres"),
            u("mmHg", "Millimeters of Mercury", "毫米汞柱", 133.322387415, "mmhg", "torr", "Torr"),
            u("inHg", "Inches of Mercury", "英寸汞柱", 3386.388640341, "inhg"),
        )
    )

    val energy = UnitCategory(
        "energy", "Energy", "能量", listOf(
            u("J", "Joules", "焦耳", 1.0, "joule", "joules"),
            u("kJ", "Kilojoules", "千焦", 1000.0, "kilojoule", "kilojoules"),
            u("cal", "Calories", "卡路里", 4.184, "calorie", "calories"),
            u("kcal", "Kilocalories", "千卡", 4184.0, "kilocalorie", "kilocalories"),
            u("Wh", "Watt-hours", "瓦时", 3600.0, "watthour", "watthours"),
            u("kWh", "Kilowatt-hours", "千瓦时", 3.6e6, "kilowatthour", "kilowatthours"),
            u("eV", "Electron Volts", "电子伏特", 1.602176634e-19, "electronvolt", "electronvolts"),
            u("BTU", "British Thermal Units", "英热单位", 1055.05585262, "btu"),
            u("ft·lbf", "Foot-pounds", "英尺磅", 1.3558179483314, "ftlb", "footpound", "footpounds"),
            u("erg", "Ergs", "尔格", 1e-7, "ergs"),
        )
    )

    val power = UnitCategory(
        "power", "Power", "功率", listOf(
            u("W", "Watts", "瓦特", 1.0, "watt", "watts"),
            u("kW", "Kilowatts", "千瓦", 1000.0, "kilowatt", "kilowatts"),
            u("MW", "Megawatts", "兆瓦", 1e6, "megawatt", "megawatts"),
            u("GW", "Gigawatts", "吉瓦", 1e9, "gigawatt", "gigawatts"),
            u("hp", "Horsepower", "马力", 745.6998715822702, "horsepower"),
            u("hpM", "Metric Horsepower", "公制马力", 735.49875, "ps"),
            u("BTU/h", "BTU per Hour", "英热单位/时", 0.29307107017222, "btuh"),
            u("ft·lbf/s", "Foot-pounds per Second", "英尺磅/秒", 1.3558179483314, "ftlbs"),
            u("cal/s", "Calories per Second", "卡路里/秒", 4.184),
        )
    )

    val data = UnitCategory(
        "data", "Data", "数据", listOf(
            u("B", "Bytes", "字节", 1.0, "byte", "bytes"),
            u("KB", "Kilobytes", "千字节", 1024.0, "kilobyte", "kilobytes"),
            u("MB", "Megabytes", "兆字节", 1024.0 * 1024, "megabyte", "megabytes"),
            u("GB", "Gigabytes", "吉字节", 1024.0 * 1024 * 1024, "gigabyte", "gigabytes"),
            u("TB", "Terabytes", "太字节", 1024.0 * 1024 * 1024 * 1024, "terabyte", "terabytes"),
            u("PB", "Petabytes", "拍字节", 1024.0 * 1024 * 1024 * 1024 * 1024, "petabyte", "petabytes"),
            u("b", "Bits", "比特", 0.125, "bit", "bits"),
            u("Kb", "Kilobits", "千比特", 1024.0 / 8, "kilobit", "kilobits"),
            u("Mb", "Megabits", "兆比特", 1024.0 * 1024 / 8, "megabit", "megabits"),
            u("Gb", "Gigabits", "吉比特", 1024.0 * 1024 * 1024 / 8, "gigabit", "gigabits"),
        )
    )

    val angle = UnitCategory(
        "angle", "Angle", "角度", listOf(
            u("°", "Degrees", "度", 1.0, "deg", "degree", "degrees"),
            u("rad", "Radians", "弧度", 180.0 / Math.PI, "radian", "radians"),
            u("grad", "Gradians", "百分度", 0.9, "gradian", "gradians", "gon"),
            u("arcmin", "Arcminutes", "角分", 1.0 / 60, "arcminute", "arcminutes"),
            u("arcsec", "Arcseconds", "角秒", 1.0 / 3600, "arcsecond", "arcseconds"),
            u("turn", "Turns", "圈", 360.0, "turns", "revolution", "revolutions"),
        )
    )

    val force = UnitCategory(
        "force", "Force", "力度", listOf(
            u("N", "Newtons", "牛顿", 1.0, "newton", "newtons"),
            u("kN", "Kilonewtons", "千牛", 1000.0, "kilonewton", "kilonewtons"),
            u("dyn", "Dynes", "达因", 1e-5, "dyne", "dynes"),
            u("lbf", "Pounds-force", "磅力", 4.4482216152605, "poundforce", "poundsforce"),
            u("kgf", "Kilogram-force", "千克力", 9.80665, "kilogramforce", "kp"),
        )
    )

    val fuel = UnitCategory(
        "fuel", "Fuel", "油耗", listOf(
            u("L/100km", "Liters per 100 km", "升/百千米", 1.0, "l/100km", "literper100km"),
            UnitDef("km/L", "Kilometers per Liter", "千米/升", 100.0, inverse = true, aliases = listOf("km/l", "kilometersperliter")),
            UnitDef("mpg", "Miles per Gallon", "英里/加仑（美）", 235.214583, inverse = true, aliases = listOf("milespergallon", "mpgus")),
            UnitDef("mpgUK", "Miles per Gallon (UK)", "英里/加仑（英）", 282.4809363, inverse = true, aliases = listOf("mpguk", "imperialmpg")),
        )
    )

    val baseCategories: List<UnitCategory> = listOf(
        length, area, volume, mass, temperature, speed, time,
        pressure, energy, power, data, angle, force, fuel,
    )

    val categories: List<UnitCategory> get() =
        (baseCategories + listOfNotNull(Currency.category)).sortedBy { it.en.lowercase(Locale.ROOT) }

    private fun defaultPairIds(categoryId: String): Pair<String, String>? = when (categoryId) {
        "length" -> "m" to "ft"
        "area" -> "m²" to "ft²"
        "volume" -> "L" to "gal"
        "mass" -> "kg" to "lb"
        "temperature" -> "°C" to "°F"
        "speed" -> "km/h" to "mph"
        "time" -> "s" to "min"
        "pressure" -> "Pa" to "psi"
        "energy" -> "J" to "kcal"
        "power" -> "W" to "hp"
        "data" -> "MB" to "GB"
        "angle" -> "°" to "rad"
        "force" -> "N" to "lbf"
        "fuel" -> "L/100km" to "mpg"
        "currency" -> if (isZh) "CNY" to "USD" else "USD" to "EUR"
        else -> null
    }

    /**
     * A sensible counterpart for a unit that was just chosen as the FROM side.
     * Picking a unit from another category switches the TO field to a compatible unit.
     */
    fun partnerForFrom(from: UnitRef): UnitRef? {
        val pair = defaultPairIds(from.categoryId) ?: return null
        val target = if (from.unit.id == pair.first) pair.second else pair.first
        return findUnit(from.categoryId, target) ?: categoryOf(from.categoryId)?.units?.firstOrNull { it.id != from.unit.id }?.let { UnitRef(from.categoryId, it) }
    }

    /** Counterpart for a unit chosen as the TO side (returns the FROM side). */
    fun partnerForTo(to: UnitRef): UnitRef? {
        val pair = defaultPairIds(to.categoryId) ?: return null
        val target = if (to.unit.id == pair.second) pair.first else pair.second
        return findUnit(to.categoryId, target) ?: categoryOf(to.categoryId)?.units?.firstOrNull { it.id != to.unit.id }?.let { UnitRef(to.categoryId, it) }
    }

    private fun categoryOf(categoryId: String): UnitCategory? = categories.firstOrNull { it.id == categoryId }

    /** Default pair (FROM, TO) for a category, e.g. m -> ft. */
    fun defaultPair(categoryId: String): Pair<UnitRef, UnitRef>? {
        val pair = defaultPairIds(categoryId) ?: return null
        val a = findUnit(categoryId, pair.first) ?: return null
        val b = findUnit(categoryId, pair.second) ?: return null
        return a to b
    }

    private val symbolIndex: Map<String, UnitRef> by lazy {
        val map = HashMap<String, UnitRef>()
        fun add(key: String, ref: UnitRef) {
            if (key.isEmpty()) return
            map.putIfAbsent(key, ref)
            map.putIfAbsent(key.lowercase(Locale.ROOT), ref)
        }
        for (cat in baseCategories) {
            for (unit in cat.units) {
                add(unit.id, UnitRef(cat.id, unit))
                for (alias in unit.aliases) add(alias, UnitRef(cat.id, unit))
            }
        }
        Currency.category?.let { cat ->
            for (unit in cat.units) {
                add(unit.id, UnitRef(cat.id, unit))
                add(unit.id.uppercase(Locale.ROOT), UnitRef(cat.id, unit))
            }
        }
        map
    }

    fun lookup(token: String): UnitRef? {
        val t = token.trim()
        if (t.isEmpty()) return null
        symbolIndex[t]?.let { return it }
        symbolIndex[t.lowercase(Locale.ROOT)]?.let { return it }
        return null
    }

    fun findUnit(categoryId: String, unitId: String): UnitRef? {
        val cat = categories.firstOrNull { it.id == categoryId } ?: return null
        val unit = cat.units.firstOrNull { it.id == unitId } ?: return null
        return UnitRef(cat.id, unit)
    }

    fun convert(value: Double, from: UnitRef, to: UnitRef): Double {
        require(from.categoryId == to.categoryId) { "Incompatible units" }
        val result = to.unit.fromBase(from.unit.toBase(value))
        return if (result.isNaN()) 0.0 else result
    }
}

/** Common currency codes and their display info. Rates are 1 USD = rate units. */
object Currency {
    const val CATEGORY_ID = "currency"

    /** Approximate fallback rates used before the first successful download. */
    private val fallbackRates = mapOf(
        "USD" to 1.0, "CNY" to 7.24, "EUR" to 0.92, "JPY" to 150.0, "GBP" to 0.79,
        "HKD" to 7.8, "TWD" to 32.0, "KRW" to 1350.0, "AUD" to 1.52, "CAD" to 1.36,
        "SGD" to 1.34, "CHF" to 0.88, "INR" to 84.0, "RUB" to 95.0, "BRL" to 5.2,
        "MXN" to 18.0, "THB" to 34.5, "MYR" to 4.4, "IDR" to 15800.0, "PHP" to 57.0,
        "VND" to 25000.0, "NZD" to 1.65, "SEK" to 10.5, "NOK" to 10.8, "DKK" to 6.9,
        "PLN" to 4.0, "TRY" to 34.0, "AED" to 3.67, "SAR" to 3.75, "ILS" to 3.7,
        "ZAR" to 18.0, "ARS" to 900.0, "CLP" to 950.0, "COP" to 4200.0, "PEN" to 3.75,
        "PKR" to 278.0, "BDT" to 118.0, "EGP" to 48.0, "NGN" to 1600.0, "KZT" to 480.0,
    )

    private val symbols = mapOf(
        "USD" to "$", "CNY" to "¥", "EUR" to "€", "JPY" to "¥", "GBP" to "£",
        "HKD" to "HK$", "TWD" to "NT$", "KRW" to "₩", "AUD" to "A$", "CAD" to "C$",
        "SGD" to "S$", "CHF" to "CHF", "INR" to "₹", "RUB" to "₽", "BRL" to "R$",
        "MXN" to "MX$", "THB" to "฿", "MYR" to "RM", "IDR" to "Rp", "PHP" to "₱",
        "VND" to "₫", "NZD" to "NZ$", "SEK" to "kr", "NOK" to "kr", "DKK" to "kr",
        "PLN" to "zł", "TRY" to "₺", "AED" to "د.إ", "SAR" to "﷼", "ILS" to "₪",
        "ZAR" to "R", "ARS" to "AR$", "CLP" to "CL$", "COP" to "COL$", "PEN" to "S/",
        "PKR" to "₨", "BDT" to "৳", "EGP" to "E£", "NGN" to "₦", "KZT" to "₸",
    )

    private val namesZh = mapOf(
        "USD" to "美元", "CNY" to "人民币", "EUR" to "欧元", "JPY" to "日元", "GBP" to "英镑",
        "HKD" to "港币", "TWD" to "新台币", "KRW" to "韩元", "AUD" to "澳元", "CAD" to "加元",
        "SGD" to "新加坡元", "CHF" to "瑞士法郎", "INR" to "印度卢比", "RUB" to "俄罗斯卢布",
        "THB" to "泰铢", "MYR" to "马来西亚林吉特", "IDR" to "印尼盾", "PHP" to "菲律宾比索",
        "VND" to "越南盾", "NZD" to "新西兰元", "BRL" to "巴西雷亚尔", "MXN" to "墨西哥比索",
        "AED" to "阿联酋迪拉姆", "SAR" to "沙特里亚尔", "ZAR" to "南非兰特", "TRY" to "土耳其里拉",
        "SEK" to "瑞典克朗", "NOK" to "挪威克朗", "DKK" to "丹麦克朗", "PLN" to "波兰兹罗提",
        "ARS" to "阿根廷比索", "CLP" to "智利比索", "COP" to "哥伦比亚比索", "PEN" to "秘鲁索尔",
        "PKR" to "巴基斯坦卢比", "BDT" to "孟加拉塔卡", "EGP" to "埃及镑", "NGN" to "尼日利亚奈拉",
        "KZT" to "哈萨克斯坦坚戈", "ILS" to "以色列新谢克尔",
    )

    private val namesEn = mapOf(
        "USD" to "US Dollar", "CNY" to "Chinese Yuan", "EUR" to "Euro", "JPY" to "Japanese Yen",
        "GBP" to "British Pound", "HKD" to "Hong Kong Dollar", "TWD" to "New Taiwan Dollar",
        "KRW" to "South Korean Won", "AUD" to "Australian Dollar", "CAD" to "Canadian Dollar",
        "SGD" to "Singapore Dollar", "CHF" to "Swiss Franc", "INR" to "Indian Rupee",
        "RUB" to "Russian Ruble", "BRL" to "Brazilian Real", "MXN" to "Mexican Peso",
        "THB" to "Thai Baht", "MYR" to "Malaysian Ringgit", "IDR" to "Indonesian Rupiah",
        "PHP" to "Philippine Peso", "VND" to "Vietnamese Dong", "NZD" to "New Zealand Dollar",
        "SEK" to "Swedish Krona", "NOK" to "Norwegian Krone", "DKK" to "Danish Krone",
        "PLN" to "Polish Zloty", "TRY" to "Turkish Lira", "AED" to "UAE Dirham",
        "SAR" to "Saudi Riyal", "ILS" to "Israeli New Shekel", "ZAR" to "South African Rand",
        "ARS" to "Argentine Peso", "CLP" to "Chilean Peso", "COP" to "Colombian Peso",
        "PEN" to "Peruvian Sol", "PKR" to "Pakistani Rupee", "BDT" to "Bangladeshi Taka",
        "EGP" to "Egyptian Pound", "NGN" to "Nigerian Naira", "KZT" to "Kazakhstani Tenge",
    )

    /** 1 USD = rate[code]. */
    var rates: Map<String, Double> = fallbackRates
        private set
    var updatedAt: Long = 0L
        private set
    var live: Boolean = false
        private set

    /** Bumped whenever cached/live rates change so Compose readers recompose. */
    var revision by mutableStateOf(0)
        private set

    fun setRates(map: Map<String, Double>, timestamp: Long) {
        if (map.isEmpty()) return
        rates = fallbackRates + map
        updatedAt = timestamp
        live = true
        rebuild()
        revision++
    }

    fun loadCached(map: Map<String, Double>, timestamp: Long) {
        if (map.isEmpty()) return
        rates = fallbackRates + map
        updatedAt = timestamp
        live = true
        rebuild()
        revision++
    }

    fun codeForSymbol(symbol: String): String? = when (symbol) {
        "$" -> "USD"
        "€" -> "EUR"
        "£" -> "GBP"
        "¥" -> "CNY"
        "￥" -> "CNY"
        "₩" -> "KRW"
        "₹" -> "INR"
        "₽" -> "RUB"
        "₺" -> "TRY"
        "₪" -> "ILS"
        "₦" -> "NGN"
        "฿" -> "THB"
        "₱" -> "PHP"
        "₫" -> "VND"
        "৳" -> "BDT"
        "₸" -> "KZT"
        else -> null
    }

    fun symbolFor(code: String): String = symbols[code] ?: code

    var category: UnitCategory? = null
        private set

    private fun rebuild() {
        val units = rates.entries.sortedBy { it.key }.map { (code, rate) ->
            UnitDef(
                id = code,
                en = namesEn[code] ?: code,
                zh = namesZh[code] ?: namesEn[code] ?: code,
                factor = if (rate != 0.0) 1.0 / rate else 1.0,
                aliases = listOf(code),
                currency = true,
            )
        }
        category = UnitCategory(CATEGORY_ID, "Currency", "货币", units)
    }

    init {
        rebuild()
    }

    fun unitFor(code: String): UnitRef? {
        val cat = category ?: return null
        val unit = cat.units.firstOrNull { it.id == code.uppercase(Locale.ROOT) } ?: return null
        return UnitRef(CATEGORY_ID, unit)
    }
}
