package ir.niooshablue.calendarapk.widget

import android.content.Context
import android.graphics.Color

/** ظاهر ویجت‌ها: رنگ پس‌زمینه، میزان شفافیت و رنگ تأکیدی — از صفحهٔ تنظیمات قابل تغییر است */
data class WidgetStyle(
    val background: Int,
    val opacity: Int,   // ۰ تا ۱۰۰
    val accent: Int
) {
    val alpha: Int get() = (opacity.coerceIn(0, 100) * 255) / 100

    /** پس‌زمینهٔ روشن (و نه خیلی شفاف) → متن تیره */
    val isLight: Boolean get() = luminance(background) > 0.55 && opacity >= 35

    val textPrimary: Int get() = if (isLight) 0xFF111827.toInt() else 0xFFFFFFFF.toInt()
    val textSecondary: Int get() = if (isLight) 0xFF4B5563.toInt() else 0xB3FFFFFF.toInt()
    val textMuted: Int get() = if (isLight) 0xFF6B7280.toInt() else 0x80FFFFFF.toInt()
    val holiday: Int get() = if (isLight) 0xFFDC2626.toInt() else 0xFFFCA5A5.toInt()
    val divider: Int get() = if (isLight) 0x1F000000 else 0x33FFFFFF

    /** رنگ تأکیدی خوانا روی پس‌زمینه */
    val accentOnBg: Int
        get() = if (isLight && luminance(accent) > 0.5) mix(accent, 0xFF000000.toInt(), 0.45f)
        else if (!isLight && luminance(accent) < 0.18) mix(accent, 0xFFFFFFFF.toInt(), 0.45f)
        else accent

    companion object {
        fun luminance(c: Int): Double {
            fun ch(v: Int): Double {
                val s = v / 255.0
                return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * ch(Color.red(c)) + 0.7152 * ch(Color.green(c)) + 0.0722 * ch(Color.blue(c))
        }

        fun mix(a: Int, b: Int, f: Float): Int = Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt()
        )
    }
}

object WidgetStyleStore {
    private const val FILE = "widget_style"
    private const val KEY_BG = "bg"
    private const val KEY_OPACITY = "opacity"
    private const val KEY_ACCENT = "accent"

    val backgrounds = listOf(
        "نیلی شب" to 0xFF1E1B4B.toInt(),
        "سرمه‌ای" to 0xFF0F172A.toInt(),
        "مشکی" to 0xFF000000.toInt(),
        "ایندیگو" to 0xFF4338CA.toInt(),
        "فیروزه‌ای" to 0xFF0E7490.toInt(),
        "زمرد" to 0xFF065F46.toInt(),
        "رز" to 0xFF9D174D.toInt(),
        "قهوه‌ای" to 0xFF78350F.toInt(),
        "خاکستری روشن" to 0xFFF1F5F9.toInt(),
        "سفید" to 0xFFFFFFFF.toInt()
    )

    val accents = listOf(
        0xFF818CF8.toInt(), 0xFF38BDF8.toInt(), 0xFF34D399.toInt(), 0xFFFBBF24.toInt(),
        0xFFF472B6.toInt(), 0xFFF87171.toInt(), 0xFFA78BFA.toInt(), 0xFF4F46E5.toInt()
    )

    fun get(context: Context): WidgetStyle {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return WidgetStyle(
            background = p.getInt(KEY_BG, backgrounds[0].second),
            opacity = p.getInt(KEY_OPACITY, 92),
            accent = p.getInt(KEY_ACCENT, accents[0])
        )
    }

    fun set(context: Context, style: WidgetStyle) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putInt(KEY_BG, style.background)
            .putInt(KEY_OPACITY, style.opacity.coerceIn(0, 100))
            .putInt(KEY_ACCENT, style.accent)
            .apply()
    }
}
