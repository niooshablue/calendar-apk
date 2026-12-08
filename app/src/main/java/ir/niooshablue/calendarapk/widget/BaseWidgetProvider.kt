package ir.niooshablue.calendarapk.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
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
