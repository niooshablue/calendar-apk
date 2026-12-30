package ir.niooshablue.calendarapk.prayer

import android.content.Context
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import java.time.LocalDate

/** شهرهای ایران (مراکز استان‌ها) با مختصات جغرافیایی */
data class City(val name: String, val lat: Double, val lon: Double)

object Cities {
    val all = listOf(
        City("تهران", 35.6892, 51.3890),
        City("کرج", 35.8355, 50.9915),
        City("مشهد", 36.2605, 59.6168),
        City("اصفهان", 32.6539, 51.6660),
        City("تبریز", 38.0800, 46.2919),
        City("شیراز", 29.5918, 52.5837),
        City("اهواز", 31.3183, 48.6706),
        City("قم", 34.6399, 50.8759),
        City("کرمانشاه", 34.3277, 47.0778),
        City("ارومیه", 37.5527, 45.0759),
        City("رشت", 37.2808, 49.5832),
        City("زاهدان", 29.4963, 60.8629),
        City("همدان", 34.7983, 48.5148),
        City("کرمان", 30.2839, 57.0834),
        City("یزد", 31.8974, 54.3569),
        City("اردبیل", 38.2498, 48.2933),
        City("بندرعباس", 27.1832, 56.2666),
        City("اراک", 34.0954, 49.7013),
        City("زنجان", 36.6736, 48.4787),
        City("سنندج", 35.3219, 46.9862),
        City("قزوین", 36.2797, 50.0049),
        City("خرم‌آباد", 33.4878, 48.3558),
        City("گرگان", 36.8427, 54.4441),
        City("ساری", 36.5633, 53.0601),
        City("بجنورد", 37.4747, 57.3290),
        City("بیرجند", 32.8663, 59.2211),
        City("ایلام", 33.6374, 46.4227),
        City("یاسوج", 30.6682, 51.5878),
        City("شهرکرد", 32.3256, 50.8644),
        City("سمنان", 35.5729, 53.3970),
        City("بوشهر", 28.9234, 50.8203)
    )

    fun name(index: Int): String = all.getOrElse(index) { all[0] }.name
}

object PrayerStore {
    private const val FILE = "settings"
    private const val KEY = "prayerCity"

    fun getCityIndex(context: Context): Int = context
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)
        .getInt(KEY, 0)
        .coerceIn(0, Cities.all.size - 1)

    fun setCityIndex(context: Context, index: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY, index.coerceIn(0, Cities.all.size - 1))
            .apply()
    }
}

/**
 * محاسبه اوقات شرعی به روش مؤسسه ژئوفیزیک دانشگاه تهران:
 * اذان صبح ۱۷.۷ درجه، اذان مغرب ۴.۵ درجه، اذان عشا ۱۴ درجه زیر افق.
 * خروجی به‌صورت ساعت محلی (اعشاری) است.
 */
object PrayerTimes {

    /** اوقات یک روز؛ همه مقادیر ساعت محلی ۰ تا ۲۴ */
    data class Times(
        val fajr: Double,      // اذان صبح
        val sunrise: Double,   // طلوع آفتاب
        val dhuhr: Double,     // اذان ظهر
        val asr: Double,       // اذان عصر
        val sunset: Double,    // غروب آفتاب
        val maghrib: Double,   // اذان مغرب
        val isha: Double,      // اذان عشا
        val midnight: Double   // نیمه‌شب شرعی
    )

    private const val TZ = 3.5
    private const val FAJR_ANGLE = 17.7
    private const val ISHA_ANGLE = 14.0
    private const val MAGHRIB_ANGLE = 4.5

    private fun julianDay(y: Int, m: Int, d: Int): Double {
        var yy = y
        var mm = m
        if (mm <= 2) { yy -= 1; mm += 12 }
        val a = yy / 100
        val b = 2 - a + a / 4
        return (365.25 * (yy + 4716)).toInt() + (30.6001 * (mm + 1)).toInt() + d + b - 1524.5
    }

    /** موقعیت خورشید: زاویه انحراف (درجه) و معادله زمان (ساعت) */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = norm(357.529 + 0.98560028 * d)
        val q = norm(280.459 + 0.98564736 * d)
        val l = norm(q + 1.915 * sin(g) + 0.020 * sin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val dec = asinDeg(sin(e) * sin(l))
        var ra = atan2Deg(cos(e) * sin(l), cos(l)) / 15.0
        ra = ra % 24.0
        val eqt = q / 15.0 - ra
        // نرمال‌سازی معادله زمان به بازه -12..12
        val eq = ((eqt + 12.0) % 24.0) - 12.0
        return dec to eq
    }

    private fun norm(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
    private fun sin(a: Double): Double = Math.sin(Math.toRadians(a))
    private fun cos(a: Double): Double = Math.cos(Math.toRadians(a))
    private fun asinDeg(x: Double): Double = Math.toDegrees(Math.asin(x))
    private fun acosDeg(x: Double): Double = Math.toDegrees(Math.acos(x))
    private fun atan2Deg(y: Double, x: Double): Double = Math.toDegrees(Math.atan2(y, x))

    /** ساعت زاویه خورشید برای ارتفاع داده‌شده */
    private fun hourAngle(alt: Double, lat: Double, dec: Double): Double {
        val x = (sin(alt) - sin(lat) * sin(dec)) / (cos(lat) * cos(dec))
        return acosDeg(x.coerceIn(-1.0, 1.0)) / 15.0
    }

    fun compute(gy: Int, gm: Int, gd: Int, city: City): Times {
        val jd = julianDay(gy, gm, gd)
        val (dec, eqt) = sunPosition(jd)
        val dhuhr = 12.0 + TZ - city.lon / 15.0 - eqt
        val horizon = -0.833
        val tSun = hourAngle(horizon, city.lat, dec)
        val sunrise = dhuhr - tSun
        val sunset = dhuhr + tSun
        val fajr = dhuhr - hourAngle(-FAJR_ANGLE, city.lat, dec)
        val isha = dhuhr + hourAngle(-ISHA_ANGLE, city.lat, dec)
        val maghrib = dhuhr + hourAngle(-MAGHRIB_ANGLE, city.lat, dec)
        // اذان عصر: وقتی سایه شیء به اندازه خودش + سایه ظهر برسد
        val asrAlt = atan2Deg(1.0, 1.0 + Math.tan(Math.toRadians(Math.abs(city.lat - dec))))
        val asr = dhuhr + hourAngle(asrAlt, city.lat, dec)
        // نیمه‌شب شرعی: وسط غروب تا اذان صبح فردا
        val (dec2, eqt2) = sunPosition(jd + 1)
        val dhuhr2 = 12.0 + TZ - city.lon / 15.0 - eqt2
        val fajr2 = dhuhr2 - hourAngle(-FAJR_ANGLE, city.lat, dec2)
        var midnight = (sunset + fajr2 + 24.0) / 2.0
        if (midnight >= 24.0) midnight -= 24.0
        return Times(fajr, sunrise, dhuhr, asr, sunset, maghrib, isha, midnight)
    }

    fun compute(d: JDate, city: City): Times {
        val g = Jalali.toGregorian(d.jy, d.jm, d.jd)
        return compute(g[0], g[1], g[2], city)
    }

    fun computeToday(city: City): Times = compute(Jalali.today(), city)

    /** ساعت اعشاری → «۰۵:۲۱» */
    fun fmt(h: Double): String {
        var t = h % 24.0
        if (t < 0) t += 24.0
        val hh = t.toInt()
        val mm = ((t - hh) * 60.0).toInt()
        return "${hh.two().toFa()}:${mm.two().toFa()}"
    }

    private fun Int.two(): String = toString().padStart(2, '0')

    /** خلاصه سه وقت اصلی برای ویجت */
    fun summary(t: Times): String =
        "اذان صبح ${fmt(t.fajr)} • اذان ظهر ${fmt(t.dhuhr)} • اذان مغرب ${fmt(t.maghrib)}"
}
