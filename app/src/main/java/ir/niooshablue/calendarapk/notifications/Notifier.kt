package ir.niooshablue.calendarapk.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import ir.niooshablue.calendarapk.R

object Notifier {
    private const val CHANNEL_ID = "reminders"

    fun ensure(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "یادآوری رویدادها",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "نوتیفیکیشن یادآوری رویدادها و جلسات"
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, id: Int, title: String, text: String) {
        ensure(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setColor(0xFF4F46E5.toInt())
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, builder.build())
    }
}
