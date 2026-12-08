package ir.niooshablue.calendarapk.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.niooshablue.calendarapk.data.AppDatabase
import ir.niooshablue.calendarapk.scheduling.ReminderScheduler
import ir.niooshablue.calendarapk.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * بعد از روشن شدن گوشی یا به‌روزرسانی برنامه، یادآورها دوباره زمان‌بندی می‌شوند
 * (در به‌روزرسانی، یادآورهای قبلی اطلاعات رویداد را برای باز کردن آن نداشتند).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = AppDatabase.get(context).eventDao()
                    ReminderScheduler.rescheduleAll(context, dao.allOnce())
                    Widgets.refreshAllNow(context.applicationContext)
                } catch (e: Exception) {
                    android.util.Log.e("BootReceiver", "reschedule failed", e)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
