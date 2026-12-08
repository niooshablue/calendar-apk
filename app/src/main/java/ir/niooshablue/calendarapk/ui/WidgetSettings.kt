package ir.niooshablue.calendarapk.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import ir.niooshablue.calendarapk.widget.ClockWidgetProvider
import ir.niooshablue.calendarapk.widget.CompactWidgetProvider
import ir.niooshablue.calendarapk.widget.HomeWidgetProvider
import ir.niooshablue.calendarapk.widget.MonthWidgetProvider
import ir.niooshablue.calendarapk.widget.TodayWidgetProvider
import ir.niooshablue.calendarapk.widget.WidgetStyle
import ir.niooshablue.calendarapk.widget.WidgetStyleStore
import ir.niooshablue.calendarapk.widget.Widgets
import kotlin.math.roundToInt

/** کارت تنظیمات ظاهر ویجت‌ها: رنگ پس‌زمینه، شفافیت، رنگ تأکیدی و افزودن ویجت */
@Composable
fun WidgetSettingsCard() {
    val context = LocalContext.current
    var style by remember { mutableStateOf(WidgetStyleStore.get(context)) }
    var opacity by remember { mutableFloatStateOf(style.opacity.toFloat()) }
    val preview = style.copy(opacity = opacity.roundToInt())

    fun apply(s: WidgetStyle) {
        style = s
        WidgetStyleStore.set(context, s)
        Widgets.refreshAll(context)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("ظاهر ویجت‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "تغییرات بلافاصله روی ویجت‌های صفحهٔ اصلی اعمال می‌شود",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            WidgetPreview(preview)

            Spacer(Modifier.height(16.dp))
            Text("رنگ پس‌زمینه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WidgetStyleStore.backgrounds.forEach { (name, c) ->
                    Swatch(
                        color = Color(c),
                        selected = style.background == c,
                        label = name,
                        onClick = { apply(style.copy(background = c, opacity = opacity.roundToInt())) }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "شفافیت",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${(100 - opacity.roundToInt()).toFa()}٪",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            // اسلایدر «شفافیت» است: راست = کدر، چپ = شفاف‌تر
            Slider(
                value = 100f - opacity,
                onValueChange = { opacity = 100f - it },
                valueRange = 0f..100f,
                onValueChangeFinished = { apply(style.copy(opacity = opacity.roundToInt())) }
            )

            Spacer(Modifier.height(6.dp))
            Text("رنگ تأکیدی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WidgetStyleStore.accents.forEach { c ->
                    Swatch(
                        color = Color(c),
                        selected = style.accent == c,
                        label = null,
                        onClick = { apply(style.copy(accent = c, opacity = opacity.roundToInt())) }
                    )
                }
            }

            val manager = remember { AppWidgetManager.getInstance(context) }
            if (manager.isRequestPinAppWidgetSupported) {
                Spacer(Modifier.height(16.dp))
                Text("افزودن ویجت به صفحهٔ اصلی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "امروز" to TodayWidgetProvider::class.java,
                        "برنامهٔ پیش رو" to HomeWidgetProvider::class.java,
                        "تقویم ماهانه" to MonthWidgetProvider::class.java,
                        "ساعت" to ClockWidgetProvider::class.java,
                        "تاریخ فشرده" to CompactWidgetProvider::class.java
                    ).forEach { (name, cls) ->
                        OutlinedButton(onClick = {
                            manager.requestPinAppWidget(ComponentName(context, cls), null, null)
                        }) {
                            Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(name, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(color: Color, selected: Boolean, label: String?, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                val light = WidgetStyle.luminance(android.graphics.Color.argb(
                    255, (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()
                )) > 0.5
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "انتخاب‌شده",
                    tint = if (light) Color.Black else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (label != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                label,
                fontSize = 10.sp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** پیش‌نمایش زنده روی یک «والپیپر» رنگی تا اثر شفافیت دیده شود */
@Composable
private fun WidgetPreview(style: WidgetStyle) {
    val today = remember { Jalali.today() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF8B5CF6), Color(0xFFF59E0B)))
            )
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(style.background).copy(alpha = style.opacity / 100f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                today.jd.toFa(),
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = Color(style.accentOnBg)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    Jalali.weekdayName(today.jy, today.jm, today.jd),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(style.textPrimary)
                )
                Text(
                    Jalali.monthTitle(today.jy, today.jm),
                    fontSize = 13.sp,
                    color = Color(style.textSecondary)
                )
            }
        }
    }
}
