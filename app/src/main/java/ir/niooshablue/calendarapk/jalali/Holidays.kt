package ir.niooshablue.calendarapk.jalali

import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField

object Holidays {

    private val solar: Map<Int, Map<Int, String>> = mapOf(
        1 to mapOf(
            1 to "عید نوروز", 2 to "عید نوروز", 3 to "عید نوروز", 4 to "عید نوروز",
            12 to "روز جمهوری اسلامی", 13 to "سیزده‌بدر"
        ),
        3 to mapOf(14 to "رحلت امام خمینی", 15 to "قیام ۱۵ خرداد"),
        11 to mapOf(22 to "پیروزی انقلاب اسلامی"),
        12 to mapOf(29 to "ملی شدن صنعت نفت")
    )

    private val lunar: Map<Int, String> = mapOf(
        109 to "تاسوعای حسینی",
        110 to "عاشورای حسینی",
        220 to "اربعین حسینی",
        228 to "رحلت پیامبر و شهادت امام حسن",
        303 to "شهادت حضرت فاطمه",
        317 to "میلاد پیامبر و امام صادق",
        713 to "ولادت امام علی",
        727 to "مبعث رسول اکرم",
        815 to "نیمه شعبان",
        921 to "شهادت امام علی",
        1001 to "عید سعید فطر",
        1002 to "تعطیل عید فطر",
        1209 to "عرفه",
        1210 to "عید سعید قربان",
        1218 to "عید سعید غدیر"
    )

    fun of(jy: Int, jm: Int, jd: Int): String? {
        solar[jm]?.get(jd)?.let { return it }
        return try {
            val g = Jalali.toGregorian(jy, jm, jd)
            val h = HijrahChronology.INSTANCE.date(LocalDate.of(g[0], g[1], g[2]))
            val key = h.get(ChronoField.MONTH_OF_YEAR) * 100 + h.get(ChronoField.DAY_OF_MONTH)
            lunar[key]
        } catch (e: Exception) {
            null
        }
    }
}
