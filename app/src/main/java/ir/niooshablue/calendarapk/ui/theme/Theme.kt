package ir.niooshablue.calendarapk.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class ThemeSpec(
    val name: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
)

val themes = listOf(
    ThemeSpec("ایندیگو", Color(0xFF4F46E5), Color(0xFF0EA5E9), Color(0xFFF59E0B)),
    ThemeSpec("اقیانوس", Color(0xFF0E7490), Color(0xFF0284C7), Color(0xFF14B8A6)),
    ThemeSpec("زمرد", Color(0xFF047857), Color(0xFF16A34A), Color(0xFFCA8A04)),
    ThemeSpec("غروب", Color(0xFFEA580C), Color(0xFFE11D48), Color(0xFF7C3AED)),
    ThemeSpec("رزگلد", Color(0xFFBE185D), Color(0xFF9D174D), Color(0xFFB45309)),
    ThemeSpec("بنفش", Color(0xFF7C3AED), Color(0xFFA855F7), Color(0xFFEC4899)),
    ThemeSpec("یاقوت", Color(0xFFDC2626), Color(0xFFEF4444), Color(0xFFF97316)),
    ThemeSpec("شب", Color(0xFF475569), Color(0xFF64748B), Color(0xFF38BDF8))
)

private fun Color.mix(other: Color, f: Float): Color = Color(
    red = red + (other.red - red) * f,
    green = green + (other.green - green) * f,
    blue = blue + (other.blue - blue) * f,
    alpha = 1f
)

private val DarkBg = Color(0xFF0F1117)
private val DarkSurface = Color(0xFF171A21)

private fun colorScheme(spec: ThemeSpec, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = spec.primary.mix(Color.White, 0.35f),
        onPrimary = Color(0xFF10131A),
        primaryContainer = spec.primary.mix(DarkBg, 0.6f),
        onPrimaryContainer = spec.primary.mix(Color.White, 0.8f),
        secondary = spec.secondary.mix(Color.White, 0.4f),
        onSecondary = Color(0xFF10131A),
        secondaryContainer = spec.secondary.mix(DarkBg, 0.6f),
        onSecondaryContainer = spec.secondary.mix(Color.White, 0.8f),
        tertiary = spec.tertiary.mix(Color.White, 0.4f),
        background = DarkBg,
        onBackground = Color(0xFFE5E7EB),
        surface = DarkSurface,
        onSurface = Color(0xFFE5E7EB),
        surfaceVariant = spec.primary.mix(DarkBg, 0.85f),
        onSurfaceVariant = Color(0xFF9CA3AF),
        outline = Color(0xFF3B4252),
        error = Color(0xFFF87171)
    )
} else {
    lightColorScheme(
        primary = spec.primary,
        onPrimary = Color.White,
        primaryContainer = spec.primary.mix(Color.White, 0.85f),
        onPrimaryContainer = spec.primary.mix(Color.Black, 0.7f),
        secondary = spec.secondary,
        onSecondary = Color.White,
        secondaryContainer = spec.secondary.mix(Color.White, 0.85f),
        onSecondaryContainer = spec.secondary.mix(Color.Black, 0.7f),
        tertiary = spec.tertiary,
        background = Color(0xFFF6F7FB),
        onBackground = Color(0xFF111827),
        surface = Color.White,
        onSurface = Color(0xFF111827),
        surfaceVariant = spec.primary.mix(Color.White, 0.92f),
        onSurfaceVariant = Color(0xFF475069),
        outline = spec.primary.mix(Color.White, 0.7f),
        error = Color(0xFFDC2626)
    )
}

@Composable
fun CalendarTheme(themeIndex: Int = 0, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val spec = themes.getOrElse(themeIndex) { themes[0] }
    MaterialTheme(
        colorScheme = colorScheme(spec, dark),
        content = content
    )
}

object ThemeStore {
    private const val FILE = "settings"
    private const val KEY = "theme"

    fun get(context: Context): Int = context
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)
        .getInt(KEY, 0)
        .coerceIn(0, themes.size - 1)

    fun set(context: Context, index: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY, index.coerceIn(0, themes.size - 1))
            .apply()
    }
}

object HolidayStore {
    private const val FILE = "settings"
    private const val KEY = "holidays"
    private const val LUNAR_KEY = "lunarOffset"

    fun get(context: Context): Boolean = context
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)
        .getBoolean(KEY, true)

    fun set(context: Context, value: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY, value)
            .apply()
    }

    /** تصحیح تعطیلات قمری: ۱- تا ۲+ روز */
    fun getLunarOffset(context: Context): Int = context
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)
        .getInt(LUNAR_KEY, 0)
        .coerceIn(-2, 2)

    fun setLunarOffset(context: Context, value: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putInt(LUNAR_KEY, value.coerceIn(-2, 2))
            .apply()
    }
}

object OccasionStore {
    private const val FILE = "settings"
    private const val KEY = "occasions"

    fun get(context: Context): Boolean = context
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)
        .getBoolean(KEY, true)

    fun set(context: Context, value: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY, value)
            .apply()
    }
}
