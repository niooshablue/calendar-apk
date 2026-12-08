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

    /**
     * lunarOffset: تصحیح تعطیلات قمری (روز) — چون تقویم قمری ممکن است
     * یک یا دو روز با تقویم رسمی اختلاف داشته باشد، کاربر می‌تواند
     * تعطیلات قمری را ۱ یا ۲ روز عقب/جلو کند.
     */
    // کش نتایج: محاسبه تقویم قمری (HijrahChronology) کند است و در هر بار رسم تقویم تکرار می‌شد
    private const val NONE = "\u0000"
    private val cache = java.util.concurrent.ConcurrentHashMap<Long, String>()

    /** بارگذاری داده‌های تقویم قمری و ماه‌های اطراف امروز در پس‌زمینه، تا باز شدن برنامه کند نشود */
    fun warmUp(lunarOffset: Int) {
        try {
            val t = Jalali.today()
            var y = t.jy
            var m = t.jm - 1
            if (m < 1) { m = 12; y-- }
            repeat(3) {
                for (d in 1..Jalali.monthLength(y, m)) of(y, m, d, lunarOffset)
                m++
                if (m > 12) { m = 1; y++ }
            }
        } catch (_: Exception) {
        }
    }

    fun of(jy: Int, jm: Int, jd: Int, lunarOffset: Int = 0): String? {
        val key = ((jy * 100L + jm) * 100L + jd) * 10L + (lunarOffset + 5)
        cache[key]?.let { return if (it == NONE) null else it }
        val r = compute(jy, jm, jd, lunarOffset)
        cache[key] = r ?: NONE
        return r
    }

    private fun compute(jy: Int, jm: Int, jd: Int, lunarOffset: Int): String? {
        solar[jm]?.get(jd)?.let { return it }
        try {
            val g = Jalali.toGregorian(jy, jm, jd)
            var h = HijrahChronology.INSTANCE.date(LocalDate.of(g[0], g[1], g[2]))
            if (lunarOffset != 0) {
                h = HijrahChronology.INSTANCE.dateEpochDay(
                    h.getLong(ChronoField.EPOCH_DAY) + lunarOffset.toLong()
                )
            }
            val key = h.get(ChronoField.MONTH_OF_YEAR) * 100 + h.get(ChronoField.DAY_OF_MONTH)
            lunar[key]?.let { return it }
        } catch (e: Exception) {
            // تقویم قمری در دسترس نیست — فقط جمعه بررسی می‌شود
        }
        // روز جمعه همیشه تعطیل است
        if (Jalali.weekdayIndex(jy, jm, jd) == 6) return "جمعه"
        return null
    }
}
