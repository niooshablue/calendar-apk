package ir.niooshablue.calendarapk.widget

import android.content.Context

/** به‌روزرسانی همه ویجت‌ها با یک فراخوانی */
object Widgets {
    fun refreshAll(context: Context) {
        val app = context.applicationContext
        TodayWidgetProvider.refresh(app)
        HomeWidgetProvider.refresh(app)
        ClockWidgetProvider.refresh(app)
    }
}
