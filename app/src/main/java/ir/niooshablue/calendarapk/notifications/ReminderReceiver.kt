package ir.niooshablue.calendarapk.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.niooshablue.calendarapk.jalali.JDate

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getIntExtra("code", 0)
        val title = intent.getStringExtra("title") ?: "یادآوری رویداد"
        val text = intent.getStringExtra("text") ?: ""
        val eventId = intent.getLongExtra("eventId", 0L)
        val jy = intent.getIntExtra("jy", 0)
        val occ = if (jy != 0) JDate(jy, intent.getIntExtra("jm", 1), intent.getIntExtra("jd", 1)) else null
        Notifier.show(context, code, title, text, eventId, occ)
    }
}
