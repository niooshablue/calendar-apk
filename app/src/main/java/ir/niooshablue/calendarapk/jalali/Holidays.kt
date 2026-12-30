package ir.niooshablue.calendarapk.jalali

import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField

/**
 * مناسبت‌های تقویم شمسی (غیرتعطیل) — کلید: ماه × ۱۰۰ + روز.
 * نمایش این موارد در تقویم قابل فعال/غیرفعال‌شدن است (OccasionStore).
 */
object Occasions {
    private val map: Map<Int, String> = mapOf(
        // فروردین
        118 to "روز سلامت",
        120 to "روز ملی فناوری هسته‌ای",
        125 to "روز بزرگداشت عطار نیشابوری",
        129 to "روز ارتش جمهوری اسلامی ایران",
        // اردیبهشت
        201 to "روز بزرگداشت سعدی",
        203 to "روز بزرگداشت شیخ بهایی، روز ملی معماری",
        210 to "روز ملی خلیج فارس",
        225 to "روز بزرگداشت فردوسی و پاسداشت زبان فارسی",
        // خرداد
        320 to "روز جهانی صنایع دستی",
        // تیر
        417 to "روز ادبیات کودک و نوجوان",
        428 to "روز بزرگداشت حکیم نظامی گنجوی",
        // مرداد
        517 to "روز خبرنگار",
        528 to "سالروز کودتای ۲۸ مرداد",
        // شهریور
        605 to "روز بزرگداشت زکریای رازی، روز داروسازی",
        608 to "روز مبارزه با تروریسم",
        613 to "روز تعاون",
        617 to "سالروز قیام ۱۷ شهریور",
        621 to "روز سینما",
        627 to "روز بزرگداشت شهریار، روز شعر و ادب فارسی",
        631 to "آغاز هفته دفاع مقدس",
        // مهر
        708 to "روز بزرگداشت مولوی",
        713 to "روز نیروی انتظامی",
        717 to "روز جهانی سالمند",
        720 to "روز بزرگداشت حافظ",
        724 to "روز پیوند اولیا و مربیان",
        // آبان
        801 to "روز آمار و برنامه‌ریزی",
        813 to "روز دانش‌آموز",
        824 to "روز کتاب، کتاب‌خوانی و کتابدار",
        // آذر
        907 to "روز نیروی هوایی",
        910 to "روز بزرگداشت ابوعلی سینا، روز پزشک",
        913 to "روز بیمه",
        916 to "روز دانشجو",
        930 to "شب یلدا (چله)",
        // بهمن
        1019 to "روز نیروی دریایی",
        // اسفند
        1105 to "روز بزرگداشت خوارزمی، روز نجوم",
        1205 to "روز بزرگداشت خواجه نصیرالدین طوسی، روز ملی مهندسی",
        1227 to "روز تئاتر"
    )

    /** مناسبت روز از تقویم شمسی — مستقل از تعطیلات */
    fun of(jm: Int, jd: Int): String? = map[jm * 100 + jd]
}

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
