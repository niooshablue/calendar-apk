package ir.niooshablue.calendarapk.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import ir.niooshablue.calendarapk.R
import ir.niooshablue.calendarapk.data.AppDatabase
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.data.TaskStatus
import ir.niooshablue.calendarapk.jalali.Holidays
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import ir.niooshablue.calendarapk.ui.formatTime
import ir.niooshablue.calendarapk.ui.theme.HolidayStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** ویجت صفحه اصلی: تاریخ امروز + رویدادهای نزدیک + لیست کارها */
class HomeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val app = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val events = AppDatabase.get(app).eventDao().allOnce()
                    val tasks = AppDatabase.get(app).taskDao().allOnce()
                    val today = Jalali.today()
                    val holiday = if (HolidayStore.get(app)) {
                        Holidays.of(today.jy, today.jm, today.jd, HolidayStore.getLunarOffset(app))
                    } else null

                    val rv = RemoteViews(app.packageName, R.layout.widget_home_layout)
                    rv.setTextViewText(R.id.home_date, Jalali.longFormat(today))
                    rv.setTextViewText(R.id.home_holiday, holiday ?: "")
                    rv.removeAllViews(R.id.home_events)
                    rv.removeAllViews(R.id.home_tasks)

                    // رویدادهای نزدیک (از امروز تا ۱۴ روز بعد)
                    val horizon = Recurrence.addDays(today, 14)
                    val upcoming = events
                        .flatMap { e -> Recurrence.occurrences(e, today, horizon).map { e to it } }
                        .sortedWith(
                            compareBy(
                                { Recurrence.sortKey(it.second) },
                                { it.first.hour },
                                { it.first.minute },
                                { it.first.id }
                            )
                        )
                        .take(5)
                    if (upcoming.isEmpty()) {
                        val row = RemoteViews(app.packageName, R.layout.widget_home_event_row)
                        row.setTextViewText(R.id.ev_dot, "")
                        row.setTextViewText(R.id.ev_time, "")
                        row.setTextViewText(R.id.ev_title, app.getString(R.string.widget_no_events))
                        rv.addView(R.id.home_events, row)
                    } else {
                        upcoming.forEach { (e, d) ->
                            val row = RemoteViews(app.packageName, R.layout.widget_home_event_row)
                            val dayPrefix = if (d == today) "" else {
                                " (${d.jd.toFa()} ${Jalali.monthNames[d.jm - 1]})"
                            }
                            row.setTextViewText(R.id.ev_dot, "\u25CF")
                            row.setTextColor(R.id.ev_dot, e.color)
                            row.setTextViewText(R.id.ev_time, formatTime(e.hour, e.minute) + dayPrefix)
                            row.setTextViewText(R.id.ev_title, e.title)
                            rv.addView(R.id.home_events, row)
                        }
                    }

                    // کارهای در انتظار انجام
                    val activeTasks = tasks.filter { it.status == TaskStatus.ACTIVE }.take(5)
                    if (activeTasks.isEmpty()) {
                        val row = RemoteViews(app.packageName, R.layout.widget_home_task_row)
                        row.setTextViewText(R.id.tk_bullet, "•")
                        row.setTextViewText(R.id.tk_title, app.getString(R.string.widget_no_tasks))
                        row.setTextViewText(R.id.tk_info, "")
                        rv.addView(R.id.home_tasks, row)
                    } else {
                        activeTasks.forEach { t ->
                            val row = RemoteViews(app.packageName, R.layout.widget_home_task_row)
                            val title = t.subject.ifBlank { t.description.ifBlank { t.caseNumber } }
                            val info = listOfNotNull(
                                if (t.courtBranch.isNotBlank()) "شعبه " + t.courtBranch else null,
                                if (t.caseNumber.isNotBlank()) "پرونده " + t.caseNumber else null,
                                t.client.ifBlank { null },
                                if (t.dueJd != 0) "موعد ${Jalali.format(JDate(t.dueJy, t.dueJm, t.dueJd))}" else null
                            ).joinToString(" — ")
                            row.setTextViewText(R.id.tk_bullet, "•")
                            row.setTextViewText(R.id.tk_title, title)
                            row.setTextViewText(R.id.tk_info, info)
                            rv.addView(R.id.home_tasks, row)
                        }
                    }

                    val manager = AppWidgetManager.getInstance(app)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(app, HomeWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) manager.updateAppWidget(ids, rv)
                } catch (_: Exception) {
                }
            }
        }
    }
}
