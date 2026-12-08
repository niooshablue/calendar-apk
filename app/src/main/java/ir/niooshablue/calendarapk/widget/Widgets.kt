package ir.niooshablue.calendarapk.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** به‌روزرسانی همهٔ ویجت‌ها با یک فراخوانی */
object Widgets {

    val kinds: List<Class<*>> = listOf(
        TodayWidgetProvider::class.java,
        HomeWidgetProvider::class.java,
        MonthWidgetProvider::class.java,
        ClockWidgetProvider::class.java,
        CompactWidgetProvider::class.java
    )

    fun hasAny(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return kinds.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
    }

    fun refreshAll(context: Context) {
        val app = context.applicationContext
        BaseWidgetProvider.widgetScope.launch { refreshAllNow(app) }
    }

    suspend fun refreshAllNow(context: Context) {
        if (!hasAny(context)) return
        try {
            val data = WidgetData.load(context)
            kinds.forEach { WidgetRenderer.renderKind(context, it, data) }
            scheduleMidnightRefresh(context)
        } catch (e: Exception) {
            android.util.Log.e("Widgets", "refresh failed", e)
        }
    }

    /** به‌روزرسانی ویجت‌ها کمی بعد از نیمه‌شب، تا تاریخ روی صفحه همیشه درست باشد */
    fun scheduleMidnightRefresh(context: Context) {
        if (!hasAny(context)) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val zone = ZoneId.systemDefault()
        val at = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() + 5_000L
        val pi = PendingIntent.getBroadcast(
            context, 7_001,
            Intent(context, WidgetTickReceiver::class.java).setAction(WidgetTickReceiver.ACTION_TICK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // بدون نیاز به مجوز آلارم دقیق؛ چند ثانیه تأخیر اهمیتی ندارد
        am.setWindow(AlarmManager.RTC_WAKEUP, at, 60_000L, pi)
    }
}

/** گیرندهٔ نیمه‌شب و تغییر ساعت/منطقهٔ زمانی */
class WidgetTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        BaseWidgetProvider.widgetScope.launch {
            try {
                MonthWidgetProvider.setOffset(context, 0)
                Widgets.refreshAllNow(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TICK = "ir.niooshablue.calendarapk.widget.MIDNIGHT"
    }
}
