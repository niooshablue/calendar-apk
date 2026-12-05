package ir.niooshablue.calendarapk.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import ir.niooshablue.calendarapk.R
import ir.niooshablue.calendarapk.jalali.Holidays
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.ui.theme.HolidayStore

/** ویجت ساعت آنالوگ با تاریخ شمسی */
class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val app = context.applicationContext
            try {
                val today = Jalali.today()
                val holiday = if (HolidayStore.get(app)) {
                    Holidays.of(today.jy, today.jm, today.jd, HolidayStore.getLunarOffset(app))
                } else null
                val rv = RemoteViews(app.packageName, R.layout.widget_clock_layout)
                rv.setTextViewText(R.id.clock_date, Jalali.longFormat(today))
                rv.setTextViewText(R.id.clock_holiday, holiday ?: "")
                val manager = AppWidgetManager.getInstance(app)
                val ids = manager.getAppWidgetIds(ComponentName(app, ClockWidgetProvider::class.java))
                if (ids.isNotEmpty()) manager.updateAppWidget(ids, rv)
            } catch (_: Exception) {
            }
        }
    }
}
