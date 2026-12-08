package ir.niooshablue.calendarapk.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * پایهٔ همهٔ ویجت‌ها: به‌روزرسانی در پس‌زمینه با goAsync انجام می‌شود تا سیستم
 * قبل از تمام شدن کار، پروسه را نکشد (علت خالی ماندن یا خطای ویجت‌ها در نسخهٔ قبل).
 */
abstract class BaseWidgetProvider : AppWidgetProvider() {

    protected fun renderAsync(context: Context) {
        val app = context.applicationContext
        val pending = goAsync()
        widgetScope.launch {
            try {
                val data = WidgetData.load(app)
                WidgetRenderer.renderKind(app, this@BaseWidgetProvider.javaClass, data)
                Widgets.scheduleMidnightRefresh(app)
            } catch (e: Exception) {
                android.util.Log.e("Widgets", "update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        renderAsync(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        // با تغییر اندازهٔ ویجت، تعداد ردیف‌ها دوباره محاسبه می‌شود
        renderAsync(context)
    }

    override fun onEnabled(context: Context) {
        Widgets.scheduleMidnightRefresh(context.applicationContext)
    }

    companion object {
        internal val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

/** تاریخ امروز به‌همراه رویدادهای روز */
class TodayWidgetProvider : BaseWidgetProvider()

/** برنامهٔ پیش رو: رویدادهای ۳۰ روز آینده و کارهای در انتظار */
class HomeWidgetProvider : BaseWidgetProvider()

/** ساعت عقربه‌ای با تاریخ شمسی */
class ClockWidgetProvider : BaseWidgetProvider()

/** تاریخ امروز در یک نوار کوچک */
class CompactWidgetProvider : BaseWidgetProvider()

/** تقویم ماهانه با دکمه‌های ماه قبل و بعد */
class MonthWidgetProvider : BaseWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val delta = when (intent.action) {
            ACTION_PREV -> -1
            ACTION_NEXT -> 1
            ACTION_RESET -> 0
            else -> null
        }
        if (delta == null) {
            super.onReceive(context, intent)
            return
        }
        val current = offset(context)
        setOffset(context, if (delta == 0) 0 else (current + delta).coerceIn(-240, 240))
        renderAsync(context)
    }

    companion object {
        const val ACTION_PREV = "ir.niooshablue.calendarapk.widget.MONTH_PREV"
        const val ACTION_NEXT = "ir.niooshablue.calendarapk.widget.MONTH_NEXT"
        const val ACTION_RESET = "ir.niooshablue.calendarapk.widget.MONTH_RESET"
        private const val PREFS = "widget_state"
        private const val KEY_OFFSET = "month_offset"

        fun offset(context: Context): Int =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_OFFSET, 0)

        fun setOffset(context: Context, value: Int) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_OFFSET, value).apply()
        }

        fun actionIntent(context: Context, action: String): PendingIntent {
            val intent = Intent(context, MonthWidgetProvider::class.java).setAction(action)
            val code = when (action) {
                ACTION_PREV -> 1
                ACTION_NEXT -> 2
                else -> 3
            }
            return PendingIntent.getBroadcast(
                context, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
