package ir.niooshablue.calendarapk.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getIntExtra("code", 0)
        val title = intent.getStringExtra("title") ?: "یادآوری رویداد"
        val text = intent.getStringExtra("text") ?: ""
        Notifier.show(context, code, title, text)
    }
}
