package ir.niooshablue.calendarapk

import android.app.Application
import ir.niooshablue.calendarapk.jalali.Holidays
import ir.niooshablue.calendarapk.notifications.Notifier
import ir.niooshablue.calendarapk.ui.theme.HolidayStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CalendarApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // کارهای سنگین آغاز برنامه در پس‌زمینه، تا نخ اصلی برای رسم تقویم آزاد بماند:
        // بارگذاری داده‌های تقویم قمری (کندترین بخش)، کش تعطیلات و باز کردن دیتابیس
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            Holidays.warmUp(HolidayStore.getLunarOffset(this@CalendarApp))
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                Notifier.ensure(this@CalendarApp)
                ir.niooshablue.calendarapk.data.AppDatabase.get(this@CalendarApp).openHelper.writableDatabase
            } catch (_: Exception) {
            }
        }
    }
}
