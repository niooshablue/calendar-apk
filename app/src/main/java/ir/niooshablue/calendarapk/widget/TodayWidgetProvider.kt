package ir.niooshablue.calendarapk.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import ir.niooshablue.calendarapk.R
import ir.niooshablue.calendarapk.data.AppDatabase
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.jalali.Holidays
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.ui.formatTime
import ir.niooshablue.calendarapk.ui.theme.HolidayStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val app = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val events = AppDatabase.get(app).eventDao().allOnce()
                    val today = Jalali.today()
                    val dayEvents = events
                        .mapNotNull { e ->
                            Recurrence.occurrences(e, today, today).firstOrNull()?.let { e }
                        }
                        .sortedBy { it.hour * 60 + it.minute }
                    val holiday = if (HolidayStore.get(app)) {
                        Holidays.of(today.jy, today.jm, today.jd, HolidayStore.getLunarOffset(app))
                    } else null
                    val dateText = buildString {
                        append(Jalali.longFormat(today))
                        if (holiday != null) append("\n").append(holiday)
                    }
                    val eventsText = if (dayEvents.isEmpty()) {
                        app.getString(R.string.widget_no_events)
                    } else {
                        dayEvents.take(5).joinToString("\n") {
                            "${formatTime(it.hour, it.minute)} — ${it.title}"
                        }
                    }
                    val rv = RemoteViews(app.packageName, R.layout.widget_layout)
                    rv.setTextViewText(R.id.widget_date, dateText)
                    rv.setTextViewText(R.id.widget_events, eventsText)
                    val manager = AppWidgetManager.getInstance(app)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(app, TodayWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) manager.updateAppWidget(ids, rv)
                } catch (_: Exception) {
                }
            }
        }
    }
}
