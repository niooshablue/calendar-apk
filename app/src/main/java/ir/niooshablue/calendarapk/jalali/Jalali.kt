package ir.niooshablue.calendarapk.jalali

import java.time.LocalDate

data class JDate(val jy: Int, val jm: Int, val jd: Int) {
    fun nextMonth(): JDate = if (jm == 12) JDate(jy + 1, 1, jd) else JDate(jy, jm + 1, jd)
    fun prevMonth(): JDate = if (jm == 1) JDate(jy - 1, 12, jd) else JDate(jy, jm - 1, jd)
    fun withDay(day: Int): JDate = copy(jd = day)
    fun text(): String = Jalali.format(this)
}

fun Int.toFa(): String {
    val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    return toString().map { if (it.isDigit()) digits[it - '0'] else it }.joinToString("")
}

fun String.toFa(): String {
    val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    return map { if (it.isDigit()) digits[it - '0'] else it }.joinToString("")
}

fun Int.twoFa(): String = toString().padStart(2, '0').toFa()

fun String.toLatinDigits(): String = map { c ->
    when (c) {
        in '۰'..'۹' -> '0' + (c - '۰')
        in '٠'..'٩' -> '0' + (c - '٠')
        else -> c
    }
}.joinToString("")

object Jalali {

    val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )
    val weekDays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    val weekDaysShort = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    private val gDm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

    private fun jalaliYearStartEpoch(jy: Int): Long {
        val g = toGregorian(jy, 1, 1)
        return LocalDate.of(g[0], g[1], g[2]).toEpochDay()
    }

    fun toJalali(gy: Int, gm: Int, gd: Int): IntArray {
        val target = LocalDate.of(gy, gm, gd).toEpochDay()
        var jy = 1300 + ((target - jalaliYearStartEpoch(1300)) / 365.2422).toInt()
        if (jy < 1178) jy = 1178
        if (jy > 1632) jy = 1632
        while (jy > 1178 && jalaliYearStartEpoch(jy) > target) jy--
        while (jy < 1632 && jalaliYearStartEpoch(jy + 1) <= target) jy++
        val doy = (target - jalaliYearStartEpoch(jy)).toInt()
        val jm = if (doy < 186) doy / 31 + 1 else (doy - 186) / 30 + 7
        val jd = if (doy < 186) doy % 31 + 1 else (doy - 186) % 30 + 1
        return intArrayOf(jy, jm, jd)
    }

    fun toGregorian(jy: Int, jm: Int, jd: Int): IntArray {
        var jyy = jy
        var gy = if (jyy > 979) 1600 else 621
        jyy -= if (jyy > 979) 979 else 0
        var days = 365 * jyy + (jyy / 33) * 8 + ((jyy % 33) + 3) / 4 + 78 + jd +
            (if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186)
        gy += 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days--
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val leap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val md = intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 12 && gd > md[gm]) {
            gd -= md[gm]
            gm++
        }
        return intArrayOf(gy, gm + 1, gd)
    }

    fun isLeap(jy: Int): Boolean {
        val g = toGregorian(jy, 12, 30)
        val j = toJalali(g[0], g[1], g[2])
        return j[0] == jy && j[1] == 12 && j[2] == 30
    }

    fun monthLength(jy: Int, jm: Int): Int =
        if (jm <= 6) 31 else if (jm <= 11) 30 else if (isLeap(jy)) 30 else 29

    fun weekdayIndex(jy: Int, jm: Int, jd: Int): Int {
        val g = toGregorian(jy, jm, jd)
        val dow = LocalDate.of(g[0], g[1], g[2]).dayOfWeek.value
        return (dow + 1) % 7
    }

    fun weekdayName(jy: Int, jm: Int, jd: Int): String = weekDays[weekdayIndex(jy, jm, jd)]

    fun today(): JDate {
        val n = LocalDate.now()
        val j = toJalali(n.year, n.monthValue, n.dayOfMonth)
        return JDate(j[0], j[1], j[2])
    }

    fun format(d: JDate): String =
        "${d.jy.toFa()}/${d.jm.twoFa()}/${d.jd.twoFa()}"

    fun longFormat(d: JDate): String =
        "${weekdayName(d.jy, d.jm, d.jd)} ${d.jd.toFa()} ${monthNames[d.jm - 1]} ${d.jy.toFa()}"

    fun monthTitle(jy: Int, jm: Int): String = "${monthNames[jm - 1]} ${jy.toFa()}"

    fun parse(text: String): JDate? {
        val parts = text.split("/")
        if (parts.size != 3) return null
        return try {
            JDate(parts[0].trim().toInt(), parts[1].trim().toInt(), parts[2].trim().toInt())
        } catch (e: NumberFormatException) {
            null
        }
    }
}
