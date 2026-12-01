package ir.niooshablue.calendarapk.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.niooshablue.calendarapk.data.AppDatabase
import ir.niooshablue.calendarapk.scheduling.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = AppDatabase.get(context).eventDao()
                    ReminderScheduler.rescheduleAll(context, dao.allOnce())
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
